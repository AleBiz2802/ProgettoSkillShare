package it.unibo.review;

import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;

import it.unibo.adv.AdvException;
import it.unibo.profile.AuthException;

import com.google.gwt.user.client.rpc.RemoteService;

@RemoteServiceRelativePath("review")
public interface ReviewService extends RemoteService {

    /**
     * Salva una recensione
     * @param review recensione da salvare
     * @throws AuthException quando utente non ha accesso al sistema
     * @throws ReviewException quando la recensione non e' coerente con le regole
     * @return l'annuncio che viene salvato
     */
    Review saveReview (Review review) throws AuthException,ReviewException;
    
}
