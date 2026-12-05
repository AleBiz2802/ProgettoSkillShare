package it.unibo.chat;

import it.unibo.adv.AdvArchiveInterface;
import it.unibo.adv.Advert;
import it.unibo.exchange.ExchangeRequest;
import it.unibo.exchange.ExchangeRequestManager;
import it.unibo.exchange.ExchangeRequestRepository;
import it.unibo.exchange.ExchangeRequestModification;
import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import it.unibo.profile.AuthenticationInterface;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;

/** Legge le chat dell'utente */
public class ChatManager {
    private static final Comparator<Date> OLDEST_FIRST = Comparator.nullsFirst(Comparator.naturalOrder());
    private final ExchangeRequestRepository requests;
    private final AdvArchiveInterface adverts;
    private final AuthenticationInterface users;
    private final Clock clock;

    /**
     * Costruisce un {@code ChatManager} che usa l'orologio di sistema.
     * @param requests repository delle <i>richieste</i>: non {@code null}
     * @param adverts  archivio degli <i>annunci</i>: non {@code null}
     * @param users    repository degli <i>utenti</i>: non {@code null}
     */
    ChatManager(ExchangeRequestRepository requests, AdvArchiveInterface adverts, AuthenticationInterface users) {
        this(requests, adverts, users, Clock.systemDefaultZone());
    }

    /**
     * Costruisce un {@code ChatManager} con l'orologio indicato.
     * @param clock orologio con cui stabilire se lo scambio di una richiesta è concluso: non {@code null}
     * @implSpec Per i test
     * @see #ChatManager(ExchangeRequestRepository, AdvArchiveInterface, AuthenticationInterface)
     */
    ChatManager(ExchangeRequestRepository requests, AdvArchiveInterface adverts, AuthenticationInterface users, Clock clock) {
        this.requests = requests;
        this.adverts = adverts;
        this.users = users;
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
     * @return una chat per ogni utente con cui c'è almeno una richiesta, in ordine di username; <br> lista vuota se
     * l'utente non ha richieste
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non esiste
     */
    public List<ChatSummary> getChats(String email) throws AuthException {
        String username = users.requireProfile(email).getUsername();

        Set<String> others = new TreeSet<>();
        for (ExchangeRequest request : requests.findRequestsByUser(username)) {
            String other = Objects.equals(username, request.getStudentUsername()) ? request.getTeacherUsername() : request.getStudentUsername();
            if (other != null) {
                others.add(other);
            }
        }
        List<ChatSummary> summaries = new ArrayList<>();
        for (String other : others) {
            summaries.add(new ChatSummary(other));
        }
        return summaries;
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
