package it.unibo.review;

import java.util.List;

public interface ReviewInterface {

    /**Salva una recensione
     * @param review recensione da salvare
     */
    void saveReview(Review review);

    /** Prende tutte le recensioni scritte per un annuncio
     * @param advertId l'id dell'annuncio per cui verra preso le recensioni
     */
    List<Review> getReviewsByAdvert(String advertId);
    
}
