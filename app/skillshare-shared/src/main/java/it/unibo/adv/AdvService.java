package it.unibo.adv;

import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;
import it.unibo.profile.AuthException;

import java.util.List;

@RemoteServiceRelativePath("adv")
public interface AdvService extends RemoteService {

    /**Pubblica un nuovo annuncio per l'utente autenticato.
     * <p>Il server normalizza e valida l'annuncio, ne compila identificativo, autore e data di pubblicazione e lo salva.</p>
     *@param adv l'annuncio compilato dall'utente
     *@return l'annuncio salvato
     *@throws AuthException con {@code NOT_AUTHENTICATED} se l'utente non è autenticato
     *@throws AdvException se l'annuncio non è conforme o il profilo non ha tag
     */
    Advert publish(Advert adv) throws AuthException, AdvException;

    /**Restituisce gli annunci dell'utente autenticato.
     *@return gli annunci dell'utente, ordinati dal più recente; lista vuota se non ne ha pubblicati
     *@throws AuthException con {@code NOT_AUTHENTICATED} se l'utente non è autenticato
     */
    List<Advert> getMyAdvs() throws AuthException;

    void removeAdvert(String advId) throws AdvException;
}
