package it.unibo.exchange;

import it.unibo.database.CollectionName;
import it.unibo.database.DatabaseCore;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

/**
 * Repository delle richieste di scambio su MapDB.
 * <p>
 * Le operazioni di scrittura non aprono transazioni
 * né eseguono commit: se ne occupa il manager.
 */
public class ExchangeRequestRepository {

    /**
     * Restituisce la collezione delle richieste,
     * indicizzata per identificativo.
     */
    private ConcurrentMap<String, ExchangeRequest> requests() {
        return DatabaseCore.collection(CollectionName.EXCHANGE_REQUESTS);
    }

    /**
     * Salva una nuova richiesta senza sovrascriverne una esistente.
     */
    public void saveRequest(ExchangeRequest request) {

        validateRequestId(request);

        if (requests().putIfAbsent(request.getId(), request) != null) {
            throw new IllegalArgumentException("La richiesta esiste già");
        }
    }

    /**
     * Cerca una richiesta tramite identificativo.
     *
     * @return la richiesta trovata oppure null
     */
    public ExchangeRequest findRequestById(String id) {

        if (id == null) {
            return null;
        }

        return requests().get(id);
    }

    /**
     * Aggiorna una richiesta esistente, incluso il suo stato.
     */
    public void updateRequest(ExchangeRequest request) {

        validateRequestId(request);

        if (requests().replace(request.getId(), request) == null) {
            throw new IllegalArgumentException("La richiesta non esiste");
        }
    }

    /**
     * Recupera tutte le richieste associate a un annuncio.
     */
    public List<ExchangeRequest> findRequestsByAdvertId(String advertId) {

        if (advertId == null) {
            return new ArrayList<>();
        }

        return requests().values().stream().filter(request -> advertId.equals(request.getAdvertId())).collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * Recupera soltanto le richieste in attesa
     * associate a uno specifico annuncio.
     */
    public List<ExchangeRequest> findPendingRequestsByAdvertId(String advertId) {

        return findRequestsByAdvertId(advertId).stream().filter(request -> request.getStatus() == ExchangeRequestStatus.ATTESA).collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * Verifica la presenza dell'identificativo.
     */
    private void validateRequestId(ExchangeRequest request) {

        if (request == null || request.getId() == null || request.getId().isBlank()) {

            throw new IllegalArgumentException("La richiesta e il suo identificativo sono obbligatori");
        }
    }
}
