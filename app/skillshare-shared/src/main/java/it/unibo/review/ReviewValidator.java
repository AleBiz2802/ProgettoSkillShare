package it.unibo.review;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class ReviewValidator {

    public static final int MAX_COMMENT_LENGTH = 500;
    public static final int MIN_RATING = 0;
    public static final int MAX_RATING = 10;

    private ReviewValidator() {}

    /**
     * Verifica la validità dei campi di una recensione.
     *
     * @param review recensione da validare
     * @return lista degli errori riscontrati,
     *         vuota se la recensione è valida
     */
    public static List<ReviewError> validate(Review review) {
        List<ReviewError> errors = new ArrayList<>();

        if(review == null){
            errors.add(ReviewError.INVALID_REVIEW);
            return errors;
        }
        if(review.getAdvertId() == null || review.getAdvertId().trim().isEmpty()){
            errors.add(ReviewError.INVALID_ADVERT);
        }
        if(review.getRating()== null){
            errors.add(ReviewError.RATING_MISSING);
        }
        else if(review.getRating() < MIN_RATING|| review.getRating() >MAX_RATING){
            errors.add(ReviewError.INVALID_RATING);
        }
        if (review.getComment() == null || review.getComment().trim().isEmpty()) {
             errors.add(ReviewError.COMMENT_MISSING);
        }
        else if (review.getComment().length() > MAX_COMMENT_LENGTH) {
            errors.add(ReviewError.COMMENT_TOO_LONG);
        }
        if(review.getCreationDate() == null){
            errors.add(ReviewError.CREATION_DATE_MISSING);
        }
        else if (review.getCreationDate().after(new Date())) {
            errors.add(ReviewError.INVALID_CREATION_DATE);
        }
        return errors;

        
    }
}
