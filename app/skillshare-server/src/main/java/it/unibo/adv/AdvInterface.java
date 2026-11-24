package it.unibo.adv;

import java.util.ArrayList;
import java.util.List;

import it.unibo.skill.Tag;

/**Accesso agli annunci salvati.
 * <p>Usato da {@link AdvManager} per salvare e recuperare gli annunci.</p>
 */
public interface AdvInterface {

    /**Salva o modifica un annuncio
     * <p>Se esiste già un annuncio con lo stesso identificativo, viene sostituito.</p>
     * @param adv annuncio da salvare
     * @throws IllegalArgumentException se <b>adv</b> è {@code null}, se l'identificativo è {@code null} o vuoto
     */
    void saveAdvert(Advert adv);

    /**Cerca un annuncio tramite il suo identificativo.
     * @param id identificativo dell'annuncio
     * @return l'<b>annuncio</b> trovato, <br> <b>null</b> se non esiste o se {@code id} è {@code null}
     */
    Advert searchAdvertById(String id);

    /**Restituisce gli annunci di un autore.
     * @param username username dell'autore
     * @return gli annunci dell'autore, ordinati dal più recente; <br> lista vuota se l'autore non ha annunci o {@code username} è {@code null}
     */
    List<Advert> getAdvertsByAuthor(String username);

    /** Restituisce gli annunci di un utente che utilizzano il tag
     * @param tag tag da cercare
     * @param username username dell'autore
     * @return la lista delle Advert dell'utente che utilizano il tag
    */
    List<Advert> getAdvertsUsingTag(Tag tag, String username);

    void removeAdvert(Advert adv);

    /** Restituisce gli annunci di un utente che utilizzano il tag
     * @return la lista di tutti gli annunci presenti sul db
     */
     ArrayList<Advert> retrieveAdverts();
}
