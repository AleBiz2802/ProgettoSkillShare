package it.unibo.exchange;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;
import it.unibo.adv.AdvRepository;
import it.unibo.adv.TimeSlot;
import it.unibo.chat.ChatEvents;
import it.unibo.chat.ChatMessageRepository;
import it.unibo.database.DatabaseTransactionRunner;
import it.unibo.profile.AuthException;
import it.unibo.profile.UserRepository;
import it.unibo.profile.UserSession;

import java.util.ArrayList;
import java.util.List;

/**
 * Implementazione server del servizio di gestione delle richieste di scambio.
 * <p>Riceve le chiamate RPC dal client e delega la logica applicativa
 * all'{@link ExchangeRequestManager}.</p>
 */
public class ExchangeRequestServiceImpl extends RemoteServiceServlet implements ExchangeRequestService {
    private final ExchangeRequestManager manager;

    /**
     * Crea l'{@link ExchangeRequestManager} con i repository di richieste, annunci, utenti e messaggi, con un
     * {@link DatabaseTransactionRunner} e con {@link ChatEvents#INSTANCE}
     */
    public ExchangeRequestServiceImpl() {
        AdvRepository adverts = new AdvRepository();

        this.manager = new ExchangeRequestManager(new ExchangeRequestRepository(), adverts, adverts, new UserRepository(), new ChatMessageRepository(), new DatabaseTransactionRunner(), ChatEvents.INSTANCE);
    }

    /** Costruttore usato nei test. */
    ExchangeRequestServiceImpl(ExchangeRequestManager manager) {
        this.manager = manager;
    }

    /**
     * {@inheritDoc}
     * @implNote legge l'email dell'utente con {@link UserSession#getEmail} e delega a
     * {@link ExchangeRequestManager#createRequest(ExchangeRequest, String)} la creazione della richiesta.
     * <br> L'identità dello <i>studente</i> è sempre quella della sessione: se la sessione manca il manager rifiuta la
     * richiesta con {@link AuthException}.
     */
    @Override
    public ExchangeRequest sendRequest(ExchangeRequest request) throws AuthException, ExchangeRequestException {
        return manager.createRequest(request, UserSession.getEmail(getThreadLocalRequest()));
    }

    /**
     * {@inheritDoc}
     * @implNote legge l'email dell'utente dalla sessione e delega il recupero della richiesta al manager.
     */
    @Override
    public ExchangeRequest getRequestForEdit(String requestId) throws AuthException, ExchangeRequestException {
        return manager.getRequestForEdit(requestId, UserSession.getEmail(getThreadLocalRequest()));
    }

    /**
     * {@inheritDoc}
     * @implNote legge l'email dell'utente dalla sessione e delega la modifica della richiesta al manager.
     */
    @Override
    public ExchangeRequest updateRequest(String requestId, ExchangeRequest request) throws AuthException, ExchangeRequestException {
        return manager.updateRequest(requestId, request, UserSession.getEmail(getThreadLocalRequest()));
    }

    /** {@inheritDoc} */
    @Override
    public ExchangeRequest accept(String requestId) throws AuthException, ExchangeRequestException {
        return manager.accept(requestId, UserSession.getEmail(getThreadLocalRequest()));
    }

    /** {@inheritDoc} */
    @Override
    public ExchangeRequest reject(String requestId) throws AuthException, ExchangeRequestException {
        return manager.reject(requestId, UserSession.getEmail(getThreadLocalRequest()));
    }

    /** {@inheritDoc} */
    @Override
    public ExchangeRequest retreat(String requestId) throws AuthException, ExchangeRequestException {
        return manager.retreat(requestId, UserSession.getEmail(getThreadLocalRequest()));
    }

    /**
     * {@inheritDoc}
     * @implNote legge l'email dell'utente con {@link UserSession#getEmail} e delega a
     * {@link ExchangeRequestManager#findOverlaps(String, TimeSlot, String)} la ricerca delle sovrapposizioni.
     */
    @Override
    public List<ExchangeRequest> findOverlaps(TimeSlot slot, String lessonDate) throws AuthException, ExchangeRequestException {
        return new ArrayList<>(manager.findOverlaps(UserSession.getEmail(getThreadLocalRequest()), slot, lessonDate));
    }   // GWT-RPC serializza solo alcune liste concrete

    /**
     * {@inheritDoc}
     * @implNote legge l'email dell'utente con {@link UserSession#getEmail} e delega a
     * {@link ExchangeRequestManager#findOccupiedDates(String, String, TimeSlot, String, String)} il calcolo delle
     * date.
     */
    @Override
    public List<String> findOccupiedDates(String advertId, TimeSlot slot, String fromDate, String toDate) throws AuthException, ExchangeRequestException {
        return new ArrayList<>(manager.findOccupiedDates(UserSession.getEmail(getThreadLocalRequest()), advertId, slot, fromDate, toDate));
    }

    /**
     * {@inheritDoc}
     * @implNote legge l'email dell'utente con {@link UserSession#getEmail} e delega a
     * {@link ExchangeRequestManager#findBlockingRequest(String, String)} la ricerca.
     */
    @Override
    public ExchangeRequest findBlockingRequest(String advertId) throws AuthException {
        return manager.findBlockingRequest(UserSession.getEmail(getThreadLocalRequest()), advertId);
    }

    /** {@inheritDoc} */
    @Override
    public List<ReceivedExchangeRequest> getReceivedRequests() throws AuthException {

        return new ArrayList<>(manager.getReceivedRequests(UserSession.getEmail(getThreadLocalRequest())));
    }
}
