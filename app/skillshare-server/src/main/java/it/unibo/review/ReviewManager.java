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

    public List<Review> getReviewsByAdvert(String advertId, String email) throws AuthException,ReviewException{
        users.requireProfile(email);

        if (advertId == null || advertId.isBlank()) {
             throw new ReviewException(List.of(ReviewError.INVALID_ADVERT));
        }

        if(adverts.searchAdvertById(advertId) == null){
            throw new ReviewException(List.of(ReviewError.ADVERT_NOT_AVAILABLE));
        }

        return reviews.getReviewsByAdvert(advertId);
    }

    public ReviewStatistics getReviewStatistics(String advertId, String email)throws AuthException, ReviewException {

        List<Review> advertReviews = getReviewsByAdvert(advertId, email);

        int positiveCount = 0;
        int negativeCount = 0;
        double totalRating = 0;

        for (Review review : advertReviews) {

            int rating = review.getRating();

            totalRating += rating;

            if (rating <= 5) {
                negativeCount++;
            }
            else {
                positiveCount++;
            }
        }

        double averageRating = advertReviews.isEmpty() ? 0.0: totalRating / advertReviews.size();

        return new ReviewStatistics(averageRating, positiveCount, negativeCount);
    }
    
}
