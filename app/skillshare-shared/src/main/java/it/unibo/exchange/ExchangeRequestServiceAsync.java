
package it.unibo.exchange;

import com.google.gwt.user.client.rpc.AsyncCallback;

/** Interfaccia asincrona del servizio RPC per le richieste di scambio. */
public interface ExchangeRequestServiceAsync {

    /**
     * Invia una richiesta di scambio al server.
     * @param callback gestisce il risultato o eventuali errori
     * @see ExchangeRequestService#sendRequest(ExchangeRequest)
     */
    void sendRequest(
            ExchangeRequest request,
            AsyncCallback<ExchangeRequest> callback
    );
}
