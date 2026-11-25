package it.unibo.exchange;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;
import it.unibo.adv.AdvRepository;
import it.unibo.database.DatabaseTransactionRunner;
import it.unibo.profile.AuthException;
import it.unibo.profile.UserRepository;
import it.unibo.profile.UserSession;

/**
 * Implementazione server del servizio di invio delle richieste di scambio.
 * <p> Riceve le chiamate RPC dal client e delega la logica applicativa all'{@link ExchangeRequestManager} </p>
 */
public class ExchangeRequestServiceImpl extends RemoteServiceServlet implements ExchangeRequestService {
    private final ExchangeRequestManager manager;

    /**
     * Crea l'{@link ExchangeRequestManager} con i repository di richieste, annunci e utenti e con un
     * {@link DatabaseTransactionRunner}
     */
    public ExchangeRequestServiceImpl() {
        this.manager = new ExchangeRequestManager(new ExchangeRequestRepository(), new AdvRepository(), new UserRepository(), new DatabaseTransactionRunner());
    }

    /** Costruttore usato nei test. */
    ExchangeRequestServiceImpl(ExchangeRequestManager manager) {
        this.manager = manager;
    }

    /**
     * {@inheritDoc}
     * @implNote legge l'email dell'utente con {@link UserSession#getEmail} e delega a
     * {@link ExchangeRequestManager#createRequest(ExchangeRequest, String)} la creazione della richiesta.
     * <br> L'identità del richiedente è sempre quella della sessione: se la sessione manca il manager rifiuta la
     * richiesta con {@link AuthException}.
     */
    @Override
    public ExchangeRequest sendRequest(ExchangeRequest request) throws AuthException, ExchangeRequestException {
        return manager.createRequest(request, UserSession.getEmail(getThreadLocalRequest()));
    }
}
