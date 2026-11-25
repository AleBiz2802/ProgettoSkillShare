package it.unibo.adv;

import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;
import it.unibo.profile.AuthException;

import java.util.List;

@RemoteServiceRelativePath("adv")
public interface AdvService extends RemoteService {

    /**
     * Pubblica un nuovo annuncio per l'utente autenticato.
     *
     * @param adv l'annuncio compilato dall'utente
     * @return l'annuncio salvato
     * @throws AuthException se l'utente non è autenticato
     * @throws AdvException  se l'annuncio non è conforme o il profilo non ha tag
     */
    Advert publish(Advert adv) throws AuthException, AdvException;

    /**
     * Restituisce gli annunci dell'utente autenticato.
     * @return gli annunci dell'utente, ordinati dal più recente
     * @throws AuthException se l'utente non è autenticato
     */
    List<Advert> getMyAdvs() throws AuthException;

    /**
     * Recupera un annuncio appartenente all'utente autenticato.
     *
     * @param id identificativo dell'annuncio
     * @return l'annuncio richiesto
     * @throws AuthException se l'utente non è autenticato
     * @throws AdvException  se l'annuncio non esiste o appartiene a un altro utente
     */
    Advert getMyAdvert(String id) throws AuthException, AdvException;

    /**
     * Modifica un annuncio appartenente all'utente autenticato.
     *
     * @param id     identificativo dell'annuncio
     * @param advert dati aggiornati dell'annuncio
     * @return l'annuncio aggiornato e salvato
     * @throws AuthException se l'utente non è autenticato
     * @throws AdvException  se l'annuncio non è disponibile o i dati non sono validi
     */
    Advert updateAdvert(String id, Advert advert) throws AuthException, AdvException;

    void removeAdvert(String advId) throws AdvException;

    /**
     * Recupera la lista degli annunci sul database a meno di quelli dell'utente loggato
     * @param author
     */
    List<Advert> retrieveAdverts(String author) throws Exception;

    /**
     * Recupera la lista degli annunci sul database solo dell'autore definito
     * @param author l'autore degli annunci da mostrare
     */
    List<Advert> retrieveAuthorsAdverts(String author);
}
