package it.unibo.adv;

import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;
import it.unibo.profile.AuthException;

import java.util.List;

@RemoteServiceRelativePath("adv")
public interface AdvService extends RemoteService {

    /**
     * Pubblica un nuovo annuncio per l'utente autenticato.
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
     * @param id identificativo dell'annuncio
     * @return l'annuncio richiesto
     * @throws AuthException se l'utente non è autenticato
     * @throws AdvException  se l'annuncio non esiste o appartiene a un altro utente
     */
    Advert getMyAdvert(String id) throws AuthException, AdvException;

    /**
     * Modifica un annuncio appartenente all'utente autenticato.
     * @param id     identificativo dell'annuncio
     * @param advert dati aggiornati dell'annuncio
     * @return l'annuncio aggiornato e salvato
     * @throws AuthException se l'utente non è autenticato
     * @throws AdvException  se l'annuncio non è disponibile o i dati non sono validi
     */
    Advert updateAdvert(String id, Advert advert) throws AuthException, AdvException;

    /**
     * Calcola gli effetti che {@link #updateAdvert(String, Advert)} avrebbe sulle richieste dell'annuncio.
     * @param id     identificativo dell'annuncio
     * @param advert annuncio da verificare
     * @return  Effetti della modifica ad {@code advert}
     * @throws AuthException se l'utente non è autenticato
     * @throws AdvException  se l'annuncio non è disponibile o i dati non sono validi
     */
    AdvertUpdateEffects previewUpdate(String id, Advert advert) throws AuthException, AdvException;

    /**
     * Rimuove un annuncio appartenente all'utente autenticato.
     * @param advId identificativo dell'annuncio
     * @throws AuthException se l'utente non è autenticato
     * @throws AdvException  se l'annuncio non esiste o appartiene a un altro utente, o con
     *                       {@link AdvError#EXCHANGE_IN_PROGRESS} se ha uno scambio accettato non concluso
     */
    void removeAdvert(String advId) throws AuthException, AdvException;

    /**
     * Recupera la lista degli annunci sul database a meno di quelli dell'utente autenticato.
     * @return gli annunci degli altri utenti
     * @throws AuthException se l'utente non è autenticato
     */
    List<Advert> getOtherUsersAdverts() throws AuthException;

    /**
     * Recupera un annuncio pubblicato da un altro utente.
     * @param id identificativo dell'annuncio
     * @return l'annuncio richiesto
     * @throws AuthException se l'utente non è autenticato
     * @throws AdvException  con {@link AdvError#ADVERT_NOT_AVAILABLE} se l'annuncio non esiste o è dell'utente
     *                       autenticato
     */
    Advert getOtherUsersAdvert(String id) throws AuthException, AdvException;

    /**
     * Recupera gli annunci pubblicati da un autore.
     * @param author username dell'autore
     * @return gli annunci dell'autore, ordinati dal più recente; lista vuota se non ne ha pubblicati
     */
    List<Advert> retrieveAuthorsAdverts(String author);
}
