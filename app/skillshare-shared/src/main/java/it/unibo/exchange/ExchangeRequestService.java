package it.unibo.exchange;

import java.util.List;

import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;
import it.unibo.adv.TimeSlot;
import it.unibo.profile.AuthException;

/** Servizio RPC per la gestione delle richieste di scambio. */
@RemoteServiceRelativePath("exchange")
public interface ExchangeRequestService extends RemoteService {

    /**
     * Invia una richiesta di scambio relativa a un annuncio.
     * <p>Il server assegna ID, <i>studente</i>, <i>insegnante</i> e stato iniziale
     * {@link ExchangeRequestStatus#WAITING}</p>
     * @param request dati della richiesta compilata dall'utente
     * @return richiesta completa dei dati assegnati dal server
     */
    ExchangeRequest sendRequest(ExchangeRequest request) throws AuthException, ExchangeRequestException;

    /**
     * Recupera una richiesta modificabile dello studente autenticato.
     * @param requestId identificativo della richiesta
     * @return la richiesta da modificare
     * @throws AuthException            se l'utente non è autenticato
     * @throws ExchangeRequestException se la richiesta non è disponibile o non è modificabile
     */
    ExchangeRequest getRequestForEdit(String requestId) throws AuthException, ExchangeRequestException;

    /**
     * Modifica una richiesta dello studente autenticato. Dopo una modifica valida, lo stato della richiesta è WAITING.
     * <p>
     * Della richiesta indicata si usano soltanto la fascia oraria, la data della lezione (nel formato ISO YYYY-MM-DD) e
     * le competenze di interesse: gli altri campi sono ignorati.
     * </p>
     * @param requestId identificativo della richiesta da modificare
     * @param request   la richiesta con i nuovi valori
     * @return la richiesta aggiornata
     * @throws AuthException            se l'utente non è autenticato
     * @throws ExchangeRequestException se la richiesta non è modificabile o i nuovi dati non sono validi
     */
    ExchangeRequest updateRequest(String requestId, ExchangeRequest request) throws AuthException, ExchangeRequestException;

    /**
     * Accetta una richiesta in attesa destinata all'insegnante autenticato.
     * @param requestId identificativo della richiesta
     * @return la richiesta accettata
     * @throws AuthException            se l'utente non è autenticato
     * @throws ExchangeRequestException se la richiesta non può essere accettata. Una sovrapposizione o l'inizio della
     *                                  lezione invalida la richiesta prima di restituire l'errore.
     */
    ExchangeRequest accept(String requestId) throws AuthException, ExchangeRequestException;

    /**
     * Rifiuta una richiesta di scambio da parte dell'insegnante.
     * @param requestId ID della richiesta
     * @return la richiesta aggiornata
     */
    ExchangeRequest reject(String requestId) throws AuthException, ExchangeRequestException;

    /**
     * Ritira una richiesta di scambio da parte dello studente.
     * @param requestId ID della richiesta
     * @return la richiesta aggiornata
     */
    ExchangeRequest retreat(String requestId) throws AuthException, ExchangeRequestException;

    /**
     * Restituisce gli scambi accettati dell'utente autenticato che si sovrappongono a una lezione.
     * <p> Le sovrapposizioni non impediscono l'invio della richiesta: servono a segnalarle all'utente. </p>
     * @param slot       fascia oraria della lezione
     * @param lessonDate data della lezione, nel formato ISO YYYY-MM-DD
     * @return gli scambi accettati, come studente o come insegnante, che si sovrappongono alla lezione;<br> lista vuota
     * se non ce ne sono
     * @throws AuthException            se l'utente non è autenticato
     * @throws ExchangeRequestException se fascia e data non identificano una lezione
     */
    List<ExchangeRequest> findOverlaps(TimeSlot slot, String lessonDate) throws AuthException, ExchangeRequestException;

    /**
     * Restituisce le date in cui l'insegnante di un annuncio è occupato per una fascia dell'annuncio.
     * <p>
     * Una data è occupata se l'insegnante ha uno scambio accettato, in qualunque ruolo, che si sovrappone alla lezione
     * della fascia in quella data: <br> sono le date per cui {@link #sendRequest(ExchangeRequest)} fallirebbe con
     * {@link ExchangeRequestError#DATE_OCCUPIED}.
     * </p>
     * @param advertId identificativo dell'annuncio
     * @param slot     fascia oraria dell'annuncio
     * @param fromDate prima data da controllare, inclusa, nel formato ISO YYYY-MM-DD
     * @param toDate   ultima data da controllare, inclusa, nel formato ISO YYYY-MM-DD
     * @return le date occupate che cadono nel giorno della fascia, in ordine cronologico, nel formato ISO YYYY-MM-DD;
     * <br> lista vuota se non ce ne sono
     * @throws AuthException            se l'utente non è autenticato
     * @throws ExchangeRequestException se l'annuncio non è disponibile, la fascia non è dell'annuncio o l'intervallo
     *                                  non è valido
     * @implNote Restituisce solo le date, senza i dati degli scambi dell'insegnante.
     */
    List<String> findOccupiedDates(String advertId, TimeSlot slot, String fromDate, String toDate) throws AuthException, ExchangeRequestException;

    /**
     * Restituisce la richiesta dell'utente autenticato che gli impedisce di inviarne un'altra per un annuncio.
     * <p> Una richiesta con {@link ExchangeRequestStatus#REJECTED} blocca l'annuncio all'utente. </p>
     * <p> Una richiesta aperta (con {@link ExchangeRequestStatus#WAITING}, {@link ExchangeRequestStatus#INVALIDATED},
     * {@link ExchangeRequestStatus#ACCEPTED} e scambio non concluso) ne impedisce un'altra <br> sono i casi per cui
     * {@link #sendRequest(ExchangeRequest)} fallirebbe con {@link ExchangeRequestError#REQUEST_REJECTED} o
     * {@link ExchangeRequestError#OPEN_REQUEST_EXISTS}, che {@link ExchangeRequestError#blockedBy(ExchangeRequest)}
     * ricava dalla richiesta. </p>
     * @param advertId identificativo dell'annuncio
     * @return la richiesta rifiutata o aperta dell'utente per l'annuncio, con il suo stato; <br> {@code null} se non
     * esistono ancora richieste
     * @throws AuthException se l'utente non è autenticato
     * @implSpec Non verifica le competenze dell'utente, che si confrontano con
     * {@link ExchangeRequestValidator#compatibleSkills}: il server ripete tutte le verifiche all'invio.
     */
    ExchangeRequest findBlockingRequest(String advertId) throws AuthException;

    /**
     * Restituisce tutte le richieste ricevute dall'insegnante autenticato, indipendentemente dal loro stato.
     * @return le richieste ricevute con il titolo degli annunci associati; lista vuota se non ce ne sono
     * @throws AuthException se l'utente non è autenticato
     */
    List<ReceivedExchangeRequest> getReceivedRequests() throws AuthException;
}
