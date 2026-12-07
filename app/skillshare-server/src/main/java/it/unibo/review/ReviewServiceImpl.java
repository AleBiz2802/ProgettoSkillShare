package it.unibo.review;

import java.util.List;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;

import it.unibo.adv.AdvRepository;
import it.unibo.database.DatabaseTransactionRunner;
import it.unibo.exchange.ExchangeRequest;
import it.unibo.exchange.ExchangeRequestRepository;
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
            new DatabaseTransactionRunner(),
            new ExchangeRequestRepository()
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
    public Review saveReview(Review review, String exchangeRequestId) throws AuthException, ReviewException {

        return manager.saveReview(review,exchangeRequestId,UserSession.getEmail(getThreadLocalRequest()));
    }

    @Override
    public ReviewStatistics getReviewStatistics(String advertId) throws ReviewException, AuthException {

        return manager.getReviewStatistics(advertId,UserSession.getEmail(getThreadLocalRequest()));
    }

    @Override
    public List<Review> getReviewsByAdvert(String advertId) throws ReviewException, AuthException {
        return manager.getReviewsByAdvert(advertId,UserSession.getEmail(getThreadLocalRequest()));
    }

    @Override
    public List<ExchangeRequest> getPendingReviewRequests() throws AuthException, ReviewException {
        return manager.getPendingReviewRequests(UserSession.getEmail(getThreadLocalRequest()));
    }
}