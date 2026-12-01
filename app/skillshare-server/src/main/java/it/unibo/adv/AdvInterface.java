package it.unibo.adv;

import java.util.ArrayList;
import java.util.List;

import it.unibo.skill.Tag;

/**
 * Accesso agli annunci salvati.
 * <p>Usato da {@link AdvManager} per salvare e recuperare gli annunci.</p>
 */
public interface AdvInterface {

    /**
     * Salva o modifica un annuncio.
     * <p>Se esiste già un annuncio con lo stesso identificativo, viene sostituito.</p>
     * @param adv annuncio da salvare
     * @throws IllegalArgumentException se {@code adv} è null, se l'identificativo è null o vuoto
     */
    void saveAdvert(Advert adv);

    /**
     * Cerca un annuncio pubblicato tramite il suo identificativo.
     * @param id identificativo dell'annuncio
     * @return l'annuncio trovato, oppure {@code null} se non esiste, è stato rimosso o l'identificativo è null
     */
    Advert searchAdvertById(String id);

    /**
     * Restituisce gli annunci pubblicati di un autore.
     * @param username username dell'autore
     * @return gli annunci pubblicati dell'autore, ordinati dal più recente; lista vuota se non sono presenti annunci
     * pubblicati o username è null
     */
    List<Advert> getAdvertsByAuthor(String username);

    /**
     * Restituisce gli annunci pubblicati di un utente che utilizzano il tag.
     * @param tag      tag da cercare
     * @param username username dell'autore
     * @return la lista degli annunci pubblicati dell'utente che utilizzano il tag
     */
    List<Advert> getAdvertsUsingTag(Tag tag, String username);

    /**
     * Rimuove logicamente un annuncio impostandone lo stato a REMOVED.
     * <p>L'annuncio rimane salvato nel database.</p>
     * @param adv annuncio da rimuovere
     * @throws IllegalArgumentException se l'annuncio o il suo identificativo non sono validi, se l'annuncio non esiste
     *                                  o è già stato rimosso
     */
    void removeAdvert(Advert adv);

    /**
     * Restituisce gli annunci pubblicati presenti nel database.
     * @return la lista degli annunci in stato PUBLISHED
     */
    ArrayList<Advert> retrieveAdverts();
}