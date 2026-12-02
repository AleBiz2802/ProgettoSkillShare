package it.unibo.review;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;

import it.unibo.adv.AdvRepository;
import it.unibo.database.DatabaseTransactionRunner;
import it.unibo.profile.AuthException;
import it.unibo.profile.UserRepository;
import it.unibo.profile.UserSession;

/**
 * Implementazione server del servizio di gestione delle recensioni.
 */
public class ReviewServiceImpl extends RemoteServiceServlet
        implements ReviewService {

    private final ReviewManager manager;

    /** Costruttore usato dal server. */
    public ReviewServiceImpl() {
        this.manager = new ReviewManager(
            new AdvRepository(),
            new UserRepository(),
            new ReviewRepository(),
            new DatabaseTransactionRunner()
        );
    }

    /** Costruttore usato nei test. */
    ReviewServiceImpl(ReviewManager manager) {
        this.manager = manager;
    }

    /**
     * {@inheritDoc}
     * @implNote Recupera l'email dalla sessione e delega
     * la logica di inserimento a ReviewManager.
     */
    @Override
    public Review saveReview(Review review)
            throws AuthException, ReviewException {

        return manager.saveReview(
            review,
            UserSession.getEmail(getThreadLocalRequest())
        );
    }
}