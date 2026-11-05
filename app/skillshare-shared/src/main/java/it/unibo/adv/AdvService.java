package it.unibo.adv;

import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;
import it.unibo.profile.AuthException;

@RemoteServiceRelativePath("adv")
public interface AdvService extends RemoteService {

    /**Pubblica un nuovo annuncio.
     * <p>Il server normalizza e valida l'annuncio, ne compila identificativo, autore e data di pubblicazione e lo salva.</p>
     *@param advert l'annuncio compilato dall'utente
     *@param mailUtente email dell'utente autore dell'annuncio
     *@return l'annuncio salvato
     *@throws AuthException se l'utente non è registrato
     *@throws AdvException se l'annuncio non è conforme o il profilo non ha tag
     */
    Advert addNewAdv(Advert advert, String mailUtente) throws AuthException, AdvException;
}
