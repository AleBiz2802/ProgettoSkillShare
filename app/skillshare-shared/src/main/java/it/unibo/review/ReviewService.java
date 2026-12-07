package it.unibo.review;

import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;

import it.unibo.exchange.ExchangeRequest;
import it.unibo.profile.AuthException;

import java.util.List;

import com.google.gwt.user.client.rpc.RemoteService;

@RemoteServiceRelativePath("review")
public interface ReviewService extends RemoteService {

    /**
     * Salva una recensione
     * @param review recensione da salvare
     * @param exchangeRequestId per segnare lo stato della recensione 
     * @throws AuthException se l'utente non e' autenticato
     * @throws ReviewException quando la recensione non e' coerente con le regole
     * @return l'annuncio che viene salvato
     */
    Review saveReview (Review review,String exchangeRequestId) throws AuthException,ReviewException;

    /**
     * Restituisce le statistiche relative a un annuncio.
     * @param advertId l'id dell'annuncio per cui verra' preso le statistiche
     * @throws ReviewException se non esiste un anunico con {@code advertId}
     * @throws AuthException se l'utente non e' autenticato
     */
    ReviewStatistics getReviewStatistics(String advertId)throws ReviewException, AuthException;

    /**
     * Restituisce tutte le recensioni scritte per l'annuncio
     * @param advertId l'id dell'annuncio per cui verra' preso le recensioni
     * @throws ReviewException se non esiste un anunico con {@code advertId}
     * @throws AuthException se l'utente non e' autenticato
     */
    List<Review> getReviewsByAdvert(String advertId)throws ReviewException, AuthException;

    /** Restituisce gli scambi ancora recensibili dall'utente. 
     * @throws AuthException se l'utente non e' autenticato
     * @throws ReviewException se la recensione non puo' essere validata
     */
    List<ExchangeRequest> getPendingReviewRequests()throws AuthException, ReviewException;
    
}
