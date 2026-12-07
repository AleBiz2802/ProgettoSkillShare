package it.unibo.exchange;

import it.unibo.database.CollectionName;
import it.unibo.database.DatabaseCore;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

/**
 * Repository delle richieste di scambio su MapDB.
 * <p> Le operazioni di scrittura non aprono transazioni né eseguono commit: se ne occupa il manager. </p>
 */
public class ExchangeRequestRepository {
    /** @return la collezione delle richieste, indicizzata per identificativo. */
    private ConcurrentMap<String,ExchangeRequest> requests() {
        return DatabaseCore.collection(CollectionName.EXCHANGE_REQUESTS);
    }

    /** Salva una nuova richiesta senza sovrascriverne una esistente. */
    public void saveRequest(ExchangeRequest request) {
        validateRequestId(request);
        if (requests().putIfAbsent(request.getId(), request) != null) {
            throw new IllegalArgumentException("La richiesta esiste già");
        }
    }

    /**
     * Cerca una richiesta tramite identificativo.
     * @return la richiesta trovata oppure null
     */
    public ExchangeRequest findRequestById(String id) {
        if (id == null) {
            return null;
        }
        return requests().get(id);
    }

    /** Aggiorna una richiesta esistente, incluso il suo stato. */
    public void updateRequest(ExchangeRequest request) {
        validateRequestId(request);
        if (requests().replace(request.getId(), request) == null) {
            throw new IllegalArgumentException("La richiesta non esiste");
        }
    }

    /**
     * @return tutte le richieste associate a un annuncio.
     */
    public List<ExchangeRequest> findRequestsByAdvertId(String advertId) {
        return advertId == null ? new ArrayList<>() : requests().values()
                .stream()
                .filter(request -> advertId.equals(request.getAdvertId()))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * @param advertId l'identificativo dell'annuncio
     * @return le richieste con {@link ExchangeRequestStatus#WAITING} associate a uno specifico annuncio.
     */
    public List<ExchangeRequest> findPendingRequestsByAdvertId(String advertId) {
        return findRequestByStatusPerAdvertId(advertId, ExchangeRequestStatus.WAITING);
    }

    /**
     * @param advertId l'identificativo dell'annuncio
     * @param status   lo stato della richiesta
     * @return le richieste con uno specifico stato associate a uno specifico annuncio.
     */
    public List<ExchangeRequest> findRequestByStatusPerAdvertId(String advertId, ExchangeRequestStatus status) {
        return (advertId == null || status == null) ? new ArrayList<>() : requests().values()
                .stream()
                .filter(request -> advertId.equals(request.getAdvertId()) && request.getStatus() == status)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * @param status lo stato delle richieste
     * @return le richieste con quello stato, di qualunque annuncio; lista vuota se lo stato è {@code null}
     */
    public List<ExchangeRequest> findRequestsByStatus(ExchangeRequestStatus status) {
        return status == null ? new ArrayList<>() : requests().values()
                .stream()
                .filter(request -> request.getStatus() == status)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * @return le richieste {@link ExchangeRequestStatus#ACCEPTED} in cui l'utente è <i>studente</i> o <i>insegnante</i>
     * (in qualunque ruolo).
     */
    public List<ExchangeRequest> findAcceptedRequestsByUser(String username) {
        return username == null ? new ArrayList<>() : requests().values()
                .stream()
                .filter(request -> request.getStatus() == ExchangeRequestStatus.ACCEPTED)
                .filter(request -> username.equals(request.getStudentUsername()) || username.equals(request.getTeacherUsername()))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * @return tutte le richieste in cui l'utente è <i>studente</i> o <i>insegnante</i> (in qualunque ruolo e stato);
     * lista vuota se lo username è {@code null}
     */
    public List<ExchangeRequest> findRequestsByUser(String username) {
        return username == null ? new ArrayList<>() : requests().values()
                .stream()
                .filter(request -> username.equals(request.getStudentUsername()) || username.equals(request.getTeacherUsername()))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * @return tutte le richieste tra i due utenti, in qualunque stato e in qualunque ruolo: l'uno <i>studente</i> e
     * l'altro <i>insegnante</i>, o viceversa; lista vuota se uno dei due username è {@code null}
     */
    public List<ExchangeRequest> findRequestsBetween(String userA, String userB) {
        return (userA == null || userB == null) ? new ArrayList<>() : requests().values()
                .stream()
                .filter(request -> (userA.equals(request.getStudentUsername()) && userB.equals(request.getTeacherUsername())) || (userB.equals(request.getStudentUsername()) && userA.equals(request.getTeacherUsername())))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /** Verifica la presenza dell'identificativo. */
    private void validateRequestId(ExchangeRequest request) {
        if (request == null || request.getId() == null || request.getId().isBlank()) {
            throw new IllegalArgumentException("La richiesta e il suo identificativo sono obbligatori");
        }
    }

    /** Restituisce gli scambi accettati e non ancora recensiti dello studente. */
    public List<ExchangeRequest> findUnreviewedRequestsByStudent(String username) {

        List<ExchangeRequest> result = new ArrayList<>();

        for (ExchangeRequest exchange :
                findAcceptedRequestsByUser(username)) {

            if (username.equals(exchange.getStudentUsername())
                    && !exchange.isReviewed()) {

                result.add(exchange);
            }
        }

        return result;
    }
}
