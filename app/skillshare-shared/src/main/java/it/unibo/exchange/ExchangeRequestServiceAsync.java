package it.unibo.exchange;

import com.google.gwt.user.client.rpc.AsyncCallback;
import it.unibo.adv.TimeSlot;

import java.util.List;

/** Interfaccia asincrona del servizio RPC per le richieste di scambio. */
public interface ExchangeRequestServiceAsync {

    /**
     * Invia una richiesta di scambio al server.
     * @see ExchangeRequestService#sendRequest(ExchangeRequest)
     */
    void sendRequest(ExchangeRequest request, AsyncCallback<ExchangeRequest> callback);

    /**
     * Richiede al server una richiesta modificabile dello studente.
     * @see ExchangeRequestService#getRequestForEdit(String)
     */
    void getRequestForEdit(String requestId, AsyncCallback<ExchangeRequest> callback);

    /**
     * Richiede al server la modifica di una richiesta di scambio.
     * @see ExchangeRequestService#updateRequest(String, ExchangeRequest)
     */
    void updateRequest(String requestId, ExchangeRequest request, AsyncCallback<ExchangeRequest> callback);

    /**
     * Accetta una richiesta di scambio.
     * @see ExchangeRequestService#accept(String)
     */
    void accept(String requestId, AsyncCallback<ExchangeRequest> callback);

    void reject(String requestId, AsyncCallback<ExchangeRequest> callback);

    void retreat(String requestId, AsyncCallback<ExchangeRequest> callback);

    /**
     * Richiede al server gli scambi accettati dell'utente che si sovrappongono a una lezione.
     * @see ExchangeRequestService#findOverlaps(TimeSlot, String)
     */
    void findOverlaps(TimeSlot slot, String lessonDate, AsyncCallback<List<ExchangeRequest>> callback);

    /**
     * Richiede al server le date in cui l'insegnante di un annuncio è occupato per una fascia.
     * @see ExchangeRequestService#findOccupiedDates(String, TimeSlot, String, String)
     */
    void findOccupiedDates(String advertId, TimeSlot slot, String fromDate, String toDate, AsyncCallback<List<String>> callback);

    /**
     * Richiede al server la richiesta che impedisce all'utente di inviarne un'altra per un annuncio.
     * @see ExchangeRequestService#findBlockingRequest(String)
     */
    void findBlockingRequest(String advertId, AsyncCallback<ExchangeRequest> callback);

    /**
     * Richiede al server tutte le richieste ricevute dall'insegnante.
     * @see ExchangeRequestService#getReceivedRequests()
     */
    void getReceivedRequests(AsyncCallback<List<ReceivedExchangeRequest>> callback);
}
