package it.unibo.review;

import it.unibo.database.DatabaseCore;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReviewRepositoryTest {

    private ReviewRepository repository;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        repository = new ReviewRepository();
    }

    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    /** Crea una recensione valida da utilizzare nei test. */
    private static Review review(String id, String advertId) {
        Review review = new Review();

        review.setId(id);
        review.setAdvertId(advertId);
        review.setRating(8);
        review.setComment("Ottima prestazione");
        review.setCreationDate(new Date(1000));

        return review;
    }

    /* ---------- COLLECTION ---------- */

    @Test
    void collection_returnsNonNullMap() {
        assertNotNull(repository.reviews());
    }

    @Test
    void collection_initiallyEmpty() {
        assertTrue(repository.reviews().isEmpty());
    }

    /* ---------- SAVE REVIEW ---------- */

    @Test
    void saveReview_validReview_storesReview() {
        Review original = review("review-1", "advert-1");

        repository.saveReview(original);

        Review saved = repository.reviews().get("review-1");

        assertNotNull(saved);
        assertEquals(original.getId(), saved.getId());
        assertEquals(original.getAdvertId(), saved.getAdvertId());
        assertEquals(original.getRating(), saved.getRating());
        assertEquals(original.getComment(), saved.getComment());
        assertEquals(original.getCreationDate(), saved.getCreationDate());
    }

    @Test
    void saveReview_multipleReviews_storesAllReviews() {
        repository.saveReview(
            review("review-1", "advert-1")
        );

        repository.saveReview(
            review("review-2", "advert-2")
        );

        assertEquals(2, repository.reviews().size());
        assertTrue(repository.reviews().containsKey("review-1"));
        assertTrue(repository.reviews().containsKey("review-2"));
    }

    @Test
    void saveReview_sameAdvert_keepsBothReviews() {
        repository.saveReview(
            review("review-1", "advert-1")
        );

        repository.saveReview(
            review("review-2", "advert-1")
        );

        assertEquals(2, repository.reviews().size());
    }

    /* ---------- INVALID REVIEW ---------- */

    @Test
    void saveReview_nullReview_throwsIAE() {
        assertThrows(
            IllegalArgumentException.class,
            () -> repository.saveReview(null)
        );

        assertTrue(repository.reviews().isEmpty());
    }

    @Test
    void saveReview_invalidId_throwsIAEAndSavesNothing() {
        assertThrows(
            IllegalArgumentException.class,
            () -> repository.saveReview(review(null, "advert-1"))
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> repository.saveReview(review("", "advert-1"))
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> repository.saveReview(review("   ", "advert-1"))
        );

        assertTrue(repository.reviews().isEmpty());
    }

    /* ---------- DUPLICATE ID ---------- */

    @Test
    void saveReview_duplicateId_throwsException() {
        repository.saveReview(
            review("review-1", "advert-1")
        );

        assertThrows(
            IllegalStateException.class,
            () -> repository.saveReview(
                review("review-1", "advert-1")
            )
        );

        assertEquals(1, repository.reviews().size());
    }

    @Test
    void saveReview_duplicateId_preservesOriginalReview() {
        Review original = review("review-1", "advert-1");
        repository.saveReview(original);

        Review duplicate = review("review-1", "advert-1");
        duplicate.setRating(2);
        duplicate.setComment("Commento modificato");

        assertThrows(
            IllegalStateException.class,
            () -> repository.saveReview(duplicate)
        );

        Review saved = repository.reviews().get("review-1");

        assertNotNull(saved);
        assertEquals(original.getRating(), saved.getRating());
        assertEquals(original.getComment(), saved.getComment());
        assertEquals(1, repository.reviews().size());
    }

    /* ---------- DATABASE ---------- */

    @Test
    void saveReview_newRepository_canAccessSavedReview() {
        repository.saveReview(
            review("review-1", "advert-1")
        );

        ReviewRepository newRepository = new ReviewRepository();

        assertNotNull(
            newRepository.reviews().get("review-1")
        );
    }
    /* ---------- GET REVIEWS BY ADVERT ---------- */

    @Test
    void getReviewsByAdvert_existingReviews_returnsMatchingReviews() {
        repository.saveReview(review("review-1", "advert-1"));
        repository.saveReview(review("review-2", "advert-1"));
        repository.saveReview(review("review-3", "advert-2"));

        List<Review> result = repository.getReviewsByAdvert("advert-1");

        assertEquals(2, result.size());

        assertTrue(result.stream().allMatch(
            r -> "advert-1".equals(r.getAdvertId())
        ));
    }

    @Test
    void getReviewsByAdvert_noMatchingReviews_returnsEmptyList() {
        repository.saveReview(review("review-1", "advert-2"));

        assertTrue(
            repository.getReviewsByAdvert("advert-1").isEmpty()
        );
    }

    @Test
    void getReviewsByAdvert_emptyCollection_returnsEmptyList() {
        assertTrue(
            repository.getReviewsByAdvert("advert-1").isEmpty()
        );
    }

    @Test
    void getReviewsByAdvert_invalidAdvertId_returnsEmptyList() {
        repository.saveReview(review("review-1", "advert-1"));

        assertTrue(repository.getReviewsByAdvert(null).isEmpty());
        assertTrue(repository.getReviewsByAdvert("").isEmpty());
        assertTrue(repository.getReviewsByAdvert("   ").isEmpty());
    }
}