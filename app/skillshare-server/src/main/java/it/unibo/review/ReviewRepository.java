package it.unibo.review;
import java.util.concurrent.ConcurrentMap;


import it.unibo.database.CollectionName;
import it.unibo.database.DatabaseCore;

public class ReviewRepository implements ReviewInterface{

     /**
     * Restituisce la collezione delle recensioni, indicizzata per identificativo.
     * @return la collezione delle recensioni
     * @implNote L'accesso diretto alla collezione non è consentito fuori dal package. Vi si accede con i metodi
     * pubblici
     */
    protected ConcurrentMap<String,Review> reviews() {
        return DatabaseCore.collection(CollectionName.REVIEWS);
    }

    /** {@InheritDoc} */
    @Override
     public void saveReview(Review review) {
        if (review == null || review.getId() == null || review.getId().isBlank()) {
            throw new IllegalArgumentException("La recensione e il suo identificativo sono obbligatori");
        }
        if (reviews().putIfAbsent(review.getId(), review) != null) {
            throw new IllegalStateException("La recensione esiste già");
        }
    }
    
}
