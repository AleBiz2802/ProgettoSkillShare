package it.unibo.chat;

import it.unibo.adv.AdvArchiveInterface;
import it.unibo.adv.Advert;
import it.unibo.database.TransactionRunner;
import it.unibo.exchange.ExchangeRequest;
import it.unibo.exchange.ExchangeRequestManager;
import it.unibo.exchange.ExchangeRequestRepository;
import it.unibo.exchange.ExchangeRequestModification;
import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import it.unibo.profile.AuthenticationInterface;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Legge le chat dell'utente e ne gestisce i messaggi e le letture.
 * <p>
 * Le richieste di un utente che attende gli aggiornamenti ({@link #waitForUpdates}) sono tenute aperte finché
 * {@link ChatEvents} non segnala un aggiornamento o finché l'attesa non scade.
 * </p>
 * <p>
 * Una chat è <i>non letta</i> se non è mai stata letta ({@link #markRead}) oppure se, dopo l'ultima lettura, l'altro
 * utente ha inviato un messaggio.
 * </p>
 */
public class ChatManager {
    private static final Comparator<Date> OLDEST_FIRST = Comparator.nullsFirst(Comparator.naturalOrder());
    private final ExchangeRequestRepository requests;
    private final ChatMessageRepository messages;
    /** Repository degli istanti di lettura delle chat */
    private final ChatReadRepository reads;
    private final AdvArchiveInterface adverts;
    private final AuthenticationInterface users;
    private final TransactionRunner transactions;
    private final ChatEvents events;
    /** Durata massima dell'attesa degli aggiornamenti */
    private final Duration waitTimeout;
    private final Clock clock;

    /**
     * Costruisce un {@code ChatManager} che usa l'orologio di sistema.
     * @param requests     repository delle <i>richieste</i>
     * @param messages     repository dei <i>messaggi</i>
     * @param reads        repository delle <i>letture</i> delle chat
     * @param adverts      archivio degli <i>annunci</i>
     * @param users        repository degli <i>utenti</i>
     * @param transactions esecutore delle <i>transazioni</i>
     * @param events       soggetto che avvisa gli utenti in attesa
     * @param waitTimeout  durata massima dell'attesa degli aggiornamenti
     */
    ChatManager(ExchangeRequestRepository requests, ChatMessageRepository messages, ChatReadRepository reads, AdvArchiveInterface adverts, AuthenticationInterface users, TransactionRunner transactions, ChatEvents events, Duration waitTimeout) {
        this(requests, messages, reads, adverts, users, transactions, events, waitTimeout, Clock.systemDefaultZone());
    }

    /**
     * Costruisce un {@code ChatManager} con l'orologio indicato.
     * @implSpec Per i test
     * @see #ChatManager(ExchangeRequestRepository, ChatMessageRepository, ChatReadRepository, AdvArchiveInterface,
     * AuthenticationInterface, TransactionRunner, ChatEvents, Duration)
     */
    ChatManager(ExchangeRequestRepository requests, ChatMessageRepository messages, ChatReadRepository reads, AdvArchiveInterface adverts, AuthenticationInterface users, TransactionRunner transactions, ChatEvents events, Duration waitTimeout, Clock clock) {
        this.requests = requests;
        this.messages = messages;
        this.reads = reads;
        this.adverts = adverts;
        this.users = users;
        this.transactions = transactions;
        this.events = events;
        this.waitTimeout = waitTimeout;
        this.clock = clock;
    }

    /**
     * @param exchangeRequests le richieste, non vuote
     * @return l'ultimo cambio di stato tra le richieste indicate; {@code null} se nessuna ha {@code updatedAt}
     */
    private static Date latestUpdate(List<ExchangeRequest> exchangeRequests) {
        return Collections.max(exchangeRequests.stream().map(ExchangeRequest::getUpdatedAt).toList(), OLDEST_FIRST);
    }

    /**
     * Restituisce le chat dell'utente.
     * @param email email dell'utente
     * @return una chat per ogni utente con cui c'è almeno una richiesta, dalla più recente rispetto all'ultimo
     * messaggio; <br> lista vuota se l'utente non ha richieste
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non esiste
     */
    public List<ChatSummary> getChats(String email) throws AuthException {
        String username = users.requireProfile(email).getUsername();
        Set<String> counterparts = counterparts(username);
        Map<String,Date> lastMessageAt = new HashMap<>(); // altro utente -> istante dell'ultimo messaggio; null senza messaggi

        for (String other : counterparts) {
            ChatMessage last = messages.findLastMessageBetween(username, other);
            lastMessageAt.put(other, last == null ? null : last.getSentAt());
        }
        return lastMessageAt.entrySet()
                .stream()
                .sorted(Map.Entry.<String,Date>comparingByValue(OLDEST_FIRST.reversed()) // ordina i valori (Date) in ordine decrescente
                        .thenComparing(Map.Entry.comparingByKey()))    // con valori identici, ordina le chiavi (String) in ordine crescente
                .map(chat -> new ChatSummary(chat.getKey(), isUnread(username, chat.getKey())))    // crea un ChatSummary con l'altro utente e lo stato di lettura
                .toList();
    }

    /**
     * Elenca gli altri utenti con cui l'utente ha almeno una richiesta.
     * @return gli username degli altri utenti, in qualunque stato e ruolo delle richieste;
     */
    private Set<String> counterparts(String username) {
        Set<String> others = new HashSet<>();
        for (ExchangeRequest request : requests.findRequestsByUser(username)) { // Le chat sono basate sulla persistenza delle richieste.
            String other = Objects.equals(username, request.getStudentUsername()) ? request.getTeacherUsername() : request.getStudentUsername();
            if (other != null) {
                others.add(other);
            }
        }
        return others;
    }

    /**
     * Verifica che tra i due utenti ci sia almeno una richiesta, in qualunque stato e ruolo.
     * @throws ChatException con {@link ChatError#CHAT_NOT_AVAILABLE} se non ce ne sono
     */
    private void requireChatAvailable(String userA, String userB) throws ChatException {
        if (requests.findRequestsBetween(userA, userB).isEmpty()) {
            throw new ChatException(ChatError.CHAT_NOT_AVAILABLE);
        }
    }

    /**
     * @param counterparts gli altri utenti delle chat del lettore
     * @return l'istante della lettura più recente tra le chat con gli utenti indicati; {@code null} se il lettore non
     * ne ha mai letta una
     */
    private Date latestRead(String reader, Set<String> counterparts) {
        return counterparts.stream()
                .map(other -> reads.findLastRead(reader, other))
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(null);
    }



    /**
     * Stabilisce se una chat è non letta.
     * @return {@code true} se il lettore non ha mai letto la chat oppure se, dopo l'ultima lettura, l'altro utente ha
     * inviato un messaggio
     */
    private boolean isUnread(String reader, String other) {
        Date lastRead = reads.findLastRead(reader, other);
        return lastRead == null || messages.hasMessageSentAfter(other, reader, lastRead);
    }

    /**
     * @param counterparts gli altri utenti delle chat dell'utente, come {@link #counterparts}
     * @return {@code true} se almeno una chat dell'utente è non letta
     */
    private boolean hasUnreadChat(String username, Set<String> counterparts) {
        return counterparts.stream().anyMatch(other -> isUnread(username, other));
    }

    /**
     * Verifica che ci sia almeno una richiesta con l'altro utente, in qualunque stato e ruolo
     * @param counterparts gli altri utenti delle chat dell'utente
     * @throws ChatException con {@link ChatError#CHAT_NOT_AVAILABLE} se non ce ne sono
     */
    private void requireChatAvailable(String other, Set<String> counterparts) throws ChatException {
        if (!counterparts.contains(other)) {
            throw new ChatException(ChatError.CHAT_NOT_AVAILABLE);
        }
    }

    /**
     * Invia un messaggio all'altro utente della chat.
     * @param email    email del mittente
     * @param receiver username del destinatario
     * @param text     testo del messaggio
     * @return il messaggio salvato, con ID e istante di invio assegnati dal server e il testo formattao
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non esiste
     * @throws ChatException con {@link ChatError#MESSAGE_EMPTY} se il testo è {@code null}, vuoto o di soli spazi, <br>
     *                       altrimenti con {@link ChatError#CHAT_NOT_AVAILABLE} se tra i due utenti non c'è nessuna
     *                       richiesta
     * @implNote mittente e destinatario sono avvisati con {@link ChatEvents#notifyUsers(String...)} dopo il commit.
     */
    public ChatMessage sendMessage(String email, String receiver, String text) throws AuthException, ChatException {
        String sender = users.requireProfile(email).getUsername();
        String trimmedText = text == null ? "" : text.trim();
        if (trimmedText.isEmpty()) {
            throw new ChatException(ChatError.MESSAGE_EMPTY);
        }
        ChatMessage sentMessage = transactions.<ChatMessage,ChatException,RuntimeException>call(() -> {
            requireChatAvailable(sender, receiver);

            ChatMessage message = new ChatMessage(UUID.randomUUID()
                    .toString(), sender, receiver, trimmedText, new Date(clock.millis()));
            messages.saveMessage(message);
            return message;
        });
        events.notifyUsers(sender, receiver);
        return sentMessage;
    }

    /**
     * Segna come letta la chat con un altro utente.
     * @param email    email del lettore
     * @param username username dell'altro utente
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non esiste
     * @throws ChatException con {@link ChatError#CHAT_NOT_AVAILABLE} se {@code username} è {@code null} o tra i due
     *                       utenti non c'è nessuna richiesta
     * @implNote Registra l'istante corrente come ultima lettura; dopo il commit il lettore è avvisato con
     * {@link ChatEvents#notifyUsers(String...)}.
     */
    public void markRead(String email, String username) throws AuthException, ChatException {
        String reader = users.requireProfile(email).getUsername();
        transactions.<Void,ChatException,RuntimeException>call(() -> {
            requireChatAvailable(reader, username);

            reads.saveLastRead(reader, username, new Date(clock.millis()));
            return null;
        });
        events.notifyUsers(reader);
    }

    /**
     * Attende gli aggiornamenti dell'utente: i messaggi nuovi della chat aperta e lo stato di lettura delle chat.
     * @param email    email dell'utente che attende
     * @param username username dell'altro utente della chat aperta; {@code null} se nessuna chat è aperta
     * @param since    istante dell'ultima lettura, il {@link ChatUpdate#getSince()} dell'ultima risposta; {@code null}
     *                 alla prima chiamata
     * @return subito, se {@code since} è {@code null} o se ci sono già messaggi della chat aperta, o letture, non
     * precedenti a {@code since}; altrimenti appena {@link ChatEvents} segnala un aggiornamento dell'utente (messaggi o
     * letture); {@code null}, senza rileggere, se alla scadenza dell'attesa non ce ne sono.
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non esiste
     * @throws ChatException con {@link ChatError#CHAT_NOT_AVAILABLE} se {@code username} non è {@code null} e tra i due
     *                       utenti non c'è nessuna richiesta
     * @implNote L'utente si registra in {@link ChatEvents} prima di leggere: un aggiornamento successivo alla lettura
     * interrompe l'attesa. <br> Le richieste dell'utente si leggono una volta per ogni lettura, per sapere con chi ha
     * una chat.
     */
    public ChatUpdate waitForUpdates(String email, String username, Date since) throws AuthException, ChatException {
        String currentUser = users.requireProfile(email).getUsername();

        CountDownLatch changed = new CountDownLatch(1);
        Runnable listener = changed::countDown;     // al primo aggiornamento scatta
        events.attach(currentUser, listener);
        try {
            Set<String> counterparts = counterparts(currentUser);
            if (username != null) {
                requireChatAvailable(username, counterparts);
            }
            Reading reading = readUpdate(currentUser, username, since, counterparts);
            if (since == null || reading.hasNews()) {
                return reading.update(); // se è la prima chiamata o ci sono già aggiornamenti
            }
            if (!changed.await(waitTimeout.toMillis(), TimeUnit.MILLISECONDS)) {
                return null; // attesa scaduta senza aggiornamenti
            }
            return readUpdate(currentUser, username, since, counterparts(currentUser)).update();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } finally {
            events.detach(currentUser, listener);
        }
    }

    /**
     * Legge gli aggiornamenti dell'utente non precedenti a {@code since}
     * @param otherUser    username dell'altro utente della chat; {@code null} se nessuna chat è aperta
     * @param since        istante dell'ultima lettura; {@code null} per tutti i messaggi della coppia
     * @param counterparts gli altri utenti delle chat dell'utente, come {@link #counterparts}
     * @return la risposta, con i messaggi in ordine di invio, e se ci sono aggiornamenti: messaggi della chat aperta, o
     * letture dell'utente, non precedenti a {@code since}
     * @implNote Un messaggio o una lettura salvati dopo questa lettura hanno un istante non precedente a quello della
     * lettura, quindi la chiamata successiva li include
     */
    private Reading readUpdate(String currentUser, String otherUser, Date since, Set<String> counterparts) {
        Date readAt = new Date(clock.millis());
        List<ChatMessage> updates = otherUser == null ? List.of() : messages.findMessagesSince(currentUser, otherUser, since);

        Date latestRead = latestRead(currentUser, counterparts);
        boolean readChanged = since != null && latestRead != null && !latestRead.before(since); // se l'utente ha letto almeno una chat dopo since

        ChatUpdate update = new ChatUpdate(updates, readAt, hasUnreadChat(currentUser, counterparts));
        return new Reading(update, !updates.isEmpty() || readChanged);
    }

    /**
     * Restituisce il contenuto della chat con un altro utente.
     * @param email    email dell'utente
     * @param username username dell'altro utente
     * @return le richieste tra i due utenti raggruppate per annuncio, nella scheda <i>Imparo</i> quelle in cui l'utente
     * è <i>studente</i> e nella scheda <i>Insegno</i> quelle in cui è <i>insegnante</i>; in ogni scheda gli annunci con
     * la <i>Richiesta aperta</i> vengono prima, poi dal più recente.
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non esiste
     * @throws ChatException con {@link ChatError#CHAT_NOT_AVAILABLE} se tra i due utenti non c'è nessuna richiesta
     */
    public ChatContent getChat(String email, String username) throws AuthException, ChatException {
        String currentUser = users.requireProfile(email).getUsername();
        List<ExchangeRequest> involved = requests.findRequestsBetween(currentUser, username);
        if (involved.isEmpty()) {
            throw new ChatException(ChatError.CHAT_NOT_AVAILABLE);
        }
        LocalDateTime now = LocalDateTime.now(clock);
        List<ExchangeRequest> asStudent = new ArrayList<>();
        List<ExchangeRequest> asTeacher = new ArrayList<>();
        for (ExchangeRequest request : involved) {
            (currentUser.equals(request.getStudentUsername()) ? asStudent : asTeacher).add(request);
        }
        return new ChatContent(username, groupByAdvert(asStudent, now), groupByAdvert(asTeacher, now));
    }

    /**
     * Raggruppa le richieste per annuncio, separando la <i>Richiesta aperta</i> dalle altre.
     * @return una voce per annuncio presente nell'archivio, con la <i>Richiesta aperta</i> e le altre richieste in
     * ordine di {@code sentAt}; le voci con la <i>Richiesta aperta</i> vengono prima, poi dal più recente
     * {@code updatedAt}
     */
    private List<AdvertRequests> groupByAdvert(List<ExchangeRequest> exchangeRequests, LocalDateTime now) {
        Map<String,List<ExchangeRequest>> byAdvert = new LinkedHashMap<>(); // con chiave advertId (String)
        for (ExchangeRequest request : exchangeRequests) {
            byAdvert.computeIfAbsent(request.getAdvertId(), key -> new ArrayList<>()).add(request);
        }
        // Ora byAdvert contiene le richieste raggruppate per annuncio
        List<AdvertRequests> entries = new ArrayList<>();

        for (Map.Entry<String,List<ExchangeRequest>> group : byAdvert.entrySet()) {
            Advert advert = adverts.searchAnyAdvertById(group.getKey());
            if (advert == null) {
                continue;
            }
            List<ExchangeRequest> ordered = new ArrayList<>(group.getValue());
            ordered.sort(Comparator.comparing(ExchangeRequest::getSentAt, OLDEST_FIRST));
            // Ordino le ExchangeRequest per sentAt

            ExchangeRequest open = ordered.stream()
                    .filter(request -> ExchangeRequestManager.isOpen(request, now))
                    .findFirst()
                    .orElse(null);              // Trovo l'unica richiesta aperta, se esiste
            Map<String,List<ExchangeRequestModification>> modifications = new HashMap<>();

            for (ExchangeRequest request : ordered) {
                if (!request.getHistory().isEmpty()) {
                    modifications.put(request.getId(), new ArrayList<>(request.getHistory()));
                }
            }

            ordered.remove(open);

            entries.add(new AdvertRequests(advert, open, ordered, modifications));
        }
        entries.sort(Comparator.comparing((AdvertRequests entry) -> entry.getOpenRequest() == null) // OLDEST_FIRST mette in cima i (la) null
                .thenComparing(entry -> latestUpdate(entry.getAllRequests()), OLDEST_FIRST.reversed()));

        return entries;
    }

    /**
     * Lettura degli aggiornamenti dell'utente.
     * @param update  la risposta da restituire a chi attende
     * @param hasNews {@code true} se la lettura rileva aggiornamenti non precedenti a {@code since}
     */
    private record Reading(ChatUpdate update, boolean hasNews) {
    }
}
