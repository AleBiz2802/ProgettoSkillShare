package it.unibo.exchange;

import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;
import it.unibo.adv.TimeSlot;
import it.unibo.profile.AuthException;

import java.util.List;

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

    /**
     * Restituisce gli scambi accettati dell'utente autenticato che si sovrappongono a una lezione.
     * <p> Le sovrapposizioni non impediscono l'invio della richiesta: servono a segnalarle all'utente. </p>
     * @param slot       fascia oraria della lezione
     * @param lessonDate data della lezione, nel formato ISO YYYY-MM-DD
     * @return gli scambi accettati, come studente o come insegnante, che si sovrappongono alla lezione;<br> lista vuota se
     * non ce ne sono
     * @throws AuthException            se l'utente non è autenticato
     * @throws ExchangeRequestException se fascia e data non identificano una lezione
     */
    List<ExchangeRequest> findOverlaps(TimeSlot slot, String lessonDate) throws AuthException, ExchangeRequestException;
}