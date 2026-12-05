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
 * Legge le chat dell'utente e ne gestisce i messaggi.
 * <p>
 * Le richieste di un utente che attende i messaggi nuovi ({@link #waitForUpdates}) sono tenute aperte finché
 * {@link ChatEvents} non segnala una novità o finché l'attesa non scade.
 * </p>
 */
public class ChatManager {
    private static final Comparator<Date> OLDEST_FIRST = Comparator.nullsFirst(Comparator.naturalOrder());
    private final ExchangeRequestRepository requests;
    private final ChatMessageRepository messages;
    private final AdvArchiveInterface adverts;
    private final AuthenticationInterface users;
    private final TransactionRunner transactions;
    private final ChatEvents events;
    /** Durata massima dell'attesa dei messaggi nuovi */
    private final Duration waitTimeout;
    private final Clock clock;

    /**
     * Costruisce un {@code ChatManager} che usa l'orologio di sistema.
     * @param requests     repository delle <i>richieste</i>: non {@code null}
     * @param messages     repository dei <i>messaggi</i>: non {@code null}
     * @param adverts      archivio degli <i>annunci</i>: non {@code null}
     * @param users        repository degli <i>utenti</i>: non {@code null}
     * @param transactions esecutore delle <i>transazioni</i>: non {@code null}
     * @param events       soggetto che avvisa gli utenti in attesa: non {@code null}
     * @param waitTimeout  durata massima dell'attesa dei messaggi nuovi: non {@code null}
     */
    ChatManager(ExchangeRequestRepository requests, ChatMessageRepository messages, AdvArchiveInterface adverts, AuthenticationInterface users, TransactionRunner transactions, ChatEvents events, Duration waitTimeout) {
        this(requests, messages, adverts, users, transactions, events, waitTimeout, Clock.systemDefaultZone());
    }

    /**
     * Costruisce un {@code ChatManager} con l'orologio indicato.
     * @param clock orologio con cui stabilire se lo scambio di una richiesta è concluso e assegnare l'istante dei
     *              messaggi e delle letture: non {@code null}
     * @implSpec Per i test
     * @see #ChatManager(ExchangeRequestRepository, ChatMessageRepository, AdvArchiveInterface, AuthenticationInterface,
     * TransactionRunner, ChatEvents, Duration)
     */
    ChatManager(ExchangeRequestRepository requests, ChatMessageRepository messages, AdvArchiveInterface adverts, AuthenticationInterface users, TransactionRunner transactions, ChatEvents events, Duration waitTimeout, Clock clock) {
        this.requests = requests;
        this.messages = messages;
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
     * messaggio; a pari istante, e per ultime quelle senza messaggi, in ordine di username; <br> lista vuota se
     * l'utente non ha richieste
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non esiste
     */
    public List<ChatSummary> getChats(String email) throws AuthException {
        String username = users.requireProfile(email).getUsername();
        Map<String,Date> lastMessageAt = new HashMap<>(); // altro utente -> istante dell'ultimo messaggio; null senza messaggi

        for (ExchangeRequest request : requests.findRequestsByUser(username)) { // Le chat sono basate sulla persistenza delle richieste.
            String other = Objects.equals(username, request.getStudentUsername()) ? request.getTeacherUsername() : request.getStudentUsername();
            if (other != null && !lastMessageAt.containsKey(other)) {
                ChatMessage last = messages.findLastMessageBetween(username, other);
                lastMessageAt.put(other, last == null ? null : last.getSentAt());
            }
        }
        return lastMessageAt.entrySet()
                .stream()
                .sorted(Map.Entry.<String,Date>comparingByValue(OLDEST_FIRST.reversed()) // ordina i valori (Date) in ordine decrescente
                        .thenComparing(Map.Entry.comparingByKey()))    // con valori identici, ordina le chiavi (String) in ordine crescente
                .map(chat -> new ChatSummary(chat.getKey()))    // crea un ChatSummary con l'altro utente
                .toList();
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
     * Attende i messaggi nuovi della chat con un altro utente.
     * @param email    email dell'utente che attende
     * @param username username dell'altro utente
     * @param since    istante dell'ultima lettura, il {@link ChatUpdate#getSince()} dell'ultima risposta; {@code null}
     *                 alla prima chiamata
     * @return i messaggi non precedenti a {@code since}, appena ce ne sono; {@code null} se alla scadenza dell'attesa
     * non ce ne sono.
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non esiste
     * @throws ChatException con {@link ChatError#CHAT_NOT_AVAILABLE} se tra i due utenti non c'è nessuna richiesta
     */
    public ChatUpdate waitForUpdates(String email, String username, Date since) throws AuthException, ChatException {
        String currentUser = users.requireProfile(email).getUsername();
        requireChatAvailable(currentUser, username);

        CountDownLatch changed = new CountDownLatch(1);
        Runnable listener = changed::countDown;     // al primo aggiornamento scatta
        events.attach(currentUser, listener);
        try {
            ChatUpdate update = readUpdate(currentUser, username, since);
            if (since == null || !update.getMessages().isEmpty()) {
                return update; // se è la prima chiamata o ci sono già messaggi
            }
            changed.await(waitTimeout.toMillis(), TimeUnit.MILLISECONDS);
            update = readUpdate(currentUser, username, since);
            return update.getMessages().isEmpty() ? null : update;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } finally {
            events.detach(currentUser, listener);
        }
    }

    /**
     * Legge i messaggi della coppia non precedenti a {@code since}
     * @param since istante dell'ultima lettura; {@code null} per tutti i messaggi della coppia
     * @return i messaggi, in ordine di invio
     * @implNote un messaggio salvato dopo questa lettura ha un istante di invio non precedente a quello della lettura,
     * quindi la chiamata successiva lo include.
     */
    private ChatUpdate readUpdate(String currentUser, String otherUser, Date since) {
        return transactions.<ChatUpdate,RuntimeException,RuntimeException>call(() -> {
            Date readAt = new Date(clock.millis());
            List<ChatMessage> updates = messages.findMessagesBetween(currentUser, otherUser)
                    .stream()
                    .filter(message -> since == null || !message.getSentAt().before(since))
                    .toList();
            return new ChatUpdate(updates, readAt);
        });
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
}
