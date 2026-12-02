package it.unibo.review;


import java.util.Date;
import java.util.List;
import java.util.UUID;

import it.unibo.adv.AdvInterface;
import it.unibo.profile.AuthException;
import it.unibo.profile.AuthenticationInterface;
import it.unibo.database.TransactionRunner;

public class ReviewManager {
    private final AdvInterface adverts;         // Repository degli annunci
    private final AuthenticationInterface users; // Repository degli autori
    private final ReviewInterface reviews; //repository delle recensioni
    private final TransactionRunner transactions;
    

    /**
     * 
     * @param adverts repository degli <i>annunci</i>: non {@code null}
     * @param users   repository degli <i>utenti</i>: non {@code null}
     * @param reviews repository delle <i>recensioni</i>: non {@code null}
     * @param transactions esecutore delle transazioni
     */
    ReviewManager(AdvInterface adverts,AuthenticationInterface users,ReviewInterface reviews, TransactionRunner transactions){
        this.adverts = adverts;
        this.users = users;
        this.reviews = reviews;
        this.transactions = transactions;
    }

    private Review persist(Review review) {
        reviews.saveReview(review);
        return review;
    }

    public Review saveReview(Review review, String email)throws AuthException, ReviewException {

       
        return transactions.<Review, AuthException, ReviewException>call(() -> {

            users.requireProfile(email);
            if (review == null) {
                throw new ReviewException(List.of(ReviewError.INVALID_REVIEW));
            }
            review.setCreationDate(new Date());

            List<ReviewError> errors = ReviewValidator.validate(review);
            if (!errors.isEmpty()) throw new ReviewException(errors);

            if (adverts.searchAdvertById(review.getAdvertId()) == null) {
                throw new ReviewException(
                    List.of(ReviewError.ADVERT_NOT_AVAILABLE)
                );
            }
            
            review.setId(UUID.randomUUID().toString());
            return persist(review);

        });

    }
    
}
