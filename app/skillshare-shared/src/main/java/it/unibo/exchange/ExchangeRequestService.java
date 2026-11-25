package it.unibo.exchange;

import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;
import it.unibo.profile.AuthException;

/** Servizio RPC per l'invio delle richieste di scambio. */
@RemoteServiceRelativePath("exchange")
public interface ExchangeRequestService extends RemoteService {

    /**
     * Invia una richiesta di scambio relativa a un annuncio.
     * <p>Il server assegna ID, richiedente, destinatario e stato iniziale {@link ExchangeRequestStatus#WAITING}</p>
     * @param request dati della richiesta compilata dall'utente
     * @return richiesta completa dei dati assegnati dal server
     */
    ExchangeRequest sendRequest(ExchangeRequest request) throws AuthException, ExchangeRequestException;
}