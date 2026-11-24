
package it.unibo.exchange;

import com.google.gwt.user.client.rpc.AsyncCallback;

/**
 * Interfaccia asincrona del servizio RPC
 * per le richieste di scambio.
 */
public interface ExchangeRequestServiceAsync {

    /**
     * Invia una richiesta di scambio al server.
     *
     * @param request dati della richiesta
     * @param callback gestisce il risultato o eventuali errori
     */
    void sendRequest(
            ExchangeRequest request,
            AsyncCallback<ExchangeRequest> callback
    );
}
