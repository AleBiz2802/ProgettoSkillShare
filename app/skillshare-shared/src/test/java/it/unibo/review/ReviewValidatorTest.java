package it.unibo.review;

import org.junit.jupiter.api.Test;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ReviewValidatorTest {

    /** Crea una recensione valida da utilizzare nei test. */
    private static Review compliantReview() {
        Review review = new Review();
        review.setAdvertId(1L);
        review.setRating(8);
        review.setComment("Ottima prestazione");
        review.setCreationDate(new Date());
        return review;
    }

    /* ---------- VALIDATE ---------- */

    @Test
    void validate_compliantReview_returnsNoErrors() {
        assertTrue(
            ReviewValidator.validate(compliantReview()).isEmpty()
        );
    }

    @Test
    void validate_nullReview_returnsInvalidReview() {
        assertEquals(
            List.of(ReviewError.INVALID_REVIEW),
            ReviewValidator.validate(null)
        );
    }

    /* ---------- ADVERT ID ---------- */

    @Test
    void validate_invalidAdvertId_returnsInvalidAdvert() {
        Review review = compliantReview();

        review.setAdvertId(null);
        assertEquals(
            List.of(ReviewError.INVALID_ADVERT),
            ReviewValidator.validate(review)
        );

        review.setAdvertId(0L);
        assertEquals(
            List.of(ReviewError.INVALID_ADVERT),
            ReviewValidator.validate(review)
        );

        review.setAdvertId(-1L);
        assertEquals(
            List.of(ReviewError.INVALID_ADVERT),
            ReviewValidator.validate(review)
        );
    }

    /* ---------- RATING ---------- */

    @Test
    void validate_missingRating_returnsRatingMissing() {
        Review review = compliantReview();
        review.setRating(null);

        assertEquals(
            List.of(ReviewError.RATING_MISSING),
            ReviewValidator.validate(review)
        );
    }

    @Test
    void validate_invalidRating_returnsInvalidRating() {
        Review review = compliantReview();

        review.setRating(ReviewValidator.MIN_RATING - 1);
        assertEquals(
            List.of(ReviewError.INVALID_RATING),
            ReviewValidator.validate(review)
        );

        review.setRating(ReviewValidator.MAX_RATING + 1);
        assertEquals(
            List.of(ReviewError.INVALID_RATING),
            ReviewValidator.validate(review)
        );
    }

    @Test
    void validate_boundaryRatings_returnsNoErrors() {
        Review review = compliantReview();

        review.setRating(ReviewValidator.MIN_RATING);
        assertTrue(ReviewValidator.validate(review).isEmpty());

        review.setRating(ReviewValidator.MAX_RATING);
        assertTrue(ReviewValidator.validate(review).isEmpty());
    }

    /* ---------- COMMENT ---------- */

    @Test
    void validate_missingComment_returnsCommentMissing() {
        Review review = compliantReview();

        review.setComment(null);
        assertEquals(
            List.of(ReviewError.COMMENT_MISSING),
            ReviewValidator.validate(review)
        );

        review.setComment("");
        assertEquals(
            List.of(ReviewError.COMMENT_MISSING),
            ReviewValidator.validate(review)
        );

        review.setComment("   ");
        assertEquals(
            List.of(ReviewError.COMMENT_MISSING),
            ReviewValidator.validate(review)
        );
    }

    @Test
    void validate_commentTooLong_returnsCommentTooLong() {
        Review review = compliantReview();

        review.setComment(
            "a".repeat(ReviewValidator.MAX_COMMENT_LENGTH + 1)
        );

        assertEquals(
            List.of(ReviewError.COMMENT_TOO_LONG),
            ReviewValidator.validate(review)
        );
    }

    @Test
    void validate_maxLengthComment_returnsNoErrors() {
        Review review = compliantReview();

        review.setComment(
            "a".repeat(ReviewValidator.MAX_COMMENT_LENGTH)
        );

        assertTrue(ReviewValidator.validate(review).isEmpty());
    }

    /* ---------- CREATION DATE ---------- */

    @Test
    void validate_missingCreationDate_returnsCreationDateMissing() {
        Review review = compliantReview();
        review.setCreationDate(null);

        assertEquals(
            List.of(ReviewError.CREATION_DATE_MISSING),
            ReviewValidator.validate(review)
        );
    }

    @Test
    void validate_futureCreationDate_returnsInvalidCreationDate() {
        Review review = compliantReview();

        review.setCreationDate(
            new Date(System.currentTimeMillis() + 86_400_000L)
        );

        assertEquals(
            List.of(ReviewError.INVALID_CREATION_DATE),
            ReviewValidator.validate(review)
        );
    }

    @Test
    void validate_pastCreationDate_returnsNoErrors() {
        Review review = compliantReview();

        review.setCreationDate(
            new Date(System.currentTimeMillis() - 86_400_000L)
        );

        assertTrue(ReviewValidator.validate(review).isEmpty());
    }

    /* ---------- MULTIPLE ERRORS ---------- */

    @Test
    void validate_multipleInvalidFields_returnsAllErrors() {
        Review review = new Review();

        List<ReviewError> errors = ReviewValidator.validate(review);

        assertEquals(
            List.of(
                ReviewError.INVALID_ADVERT,
                ReviewError.RATING_MISSING,
                ReviewError.COMMENT_MISSING,
                ReviewError.CREATION_DATE_MISSING
            ),
            errors
        );
    }
}