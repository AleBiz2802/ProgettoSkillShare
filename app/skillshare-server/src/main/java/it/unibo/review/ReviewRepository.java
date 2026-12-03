package it.unibo.review;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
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

    @Override
    public List<Review> getReviewsByAdvert(String advertId) {
        List<Review> advertReviews = new ArrayList<Review>();
        if(advertId == null || advertId.isBlank()){
            return advertReviews;
        }
        
        for(Review review : reviews().values()){
            if(Objects.equals(review.getAdvertId(), advertId)){
                advertReviews.add(review);
            }
        }
        return advertReviews;
    }
    
}
