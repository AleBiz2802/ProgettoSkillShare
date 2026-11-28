package it.unibo.exchange;

import java.util.List;

import com.google.gwt.user.client.rpc.AsyncCallback;

import it.unibo.adv.TimeSlot;

/** Interfaccia asincrona del servizio RPC per le richieste di scambio. */
public interface ExchangeRequestServiceAsync {

    /**
     * Invia una richiesta di scambio al server.
     * @param callback gestisce il risultato o eventuali errori
     * @see ExchangeRequestService#sendRequest(ExchangeRequest)
     */
    void sendRequest(ExchangeRequest request, AsyncCallback<ExchangeRequest> callback);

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
}
