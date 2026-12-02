package it.unibo.review;

import it.unibo.adv.Advert;
import it.unibo.adv.AdvRepository;
import it.unibo.database.DatabaseCore;
import it.unibo.database.DatabaseTransactionRunner;
import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import it.unibo.profile.StoredUser;
import it.unibo.profile.User;
import it.unibo.profile.UserRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReviewManagerTest {

    private static final String MAIL = "a@b.it";
    private static final String USERNAME = "username";
    private static final String ADVERT_ID = "adv-1";

    private AdvRepository adverts;
    private UserRepository users;
    private ReviewRepository reviews;
    private ReviewManager manager;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();

        adverts = new AdvRepository();
        users = new UserRepository();
        reviews = new ReviewRepository();

        manager = new ReviewManager(
            adverts,
            users,
            reviews,
            new DatabaseTransactionRunner()
        );

        registerUser();
        registerAdvert();

        DatabaseCore.commit();
    }

    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    /** Registra l'utente utilizzato nei test. */
    private void registerUser() {
        User profile = new User(MAIL);
        profile.setUsername(USERNAME);

        users.save(new StoredUser(profile, "pwdHash"));
    }

    /** Salva l'annuncio utilizzato nei test. */
    private void registerAdvert() {
        Advert advert = new Advert();

        advert.setId(ADVERT_ID);
        advert.setTitle("Lezioni di Java");
        advert.setAuthor("altroAutore");
        advert.setPublicationDate(new Date());

        adverts.saveAdvert(advert);
    }

    /** Crea una recensione conforme da inviare al manager. */
    private static Review compliantReview() {
        Review review = new Review();

        review.setAdvertId(ADVERT_ID);
        review.setRating(8);
        review.setComment("Ottima prestazione");

        return review;
    }

    /* ---------- SAVE REVIEW ---------- */

    @Test
    void saveReview_compliantReview_savesReview() throws Exception {
        Review saved = manager.saveReview(compliantReview(), MAIL);

        assertNotNull(saved);
        assertNotNull(saved.getId());
        assertNotNull(saved.getCreationDate());

        Review stored = reviews.reviews().get(saved.getId());

        assertNotNull(stored);
        assertEquals(ADVERT_ID, stored.getAdvertId());
        assertEquals(8, stored.getRating());
        assertEquals("Ottima prestazione", stored.getComment());
        assertEquals(saved.getCreationDate(), stored.getCreationDate());
        assertEquals(1, reviews.reviews().size());
    }

    @Test
    void saveReview_clientIdAndDate_savesServerAssignedValues()
            throws Exception {

        Review review = compliantReview();

        review.setId("client-id");
        review.setCreationDate(new Date(0));

        Date beforeSaving = new Date();

        Review saved = manager.saveReview(review, MAIL);

        assertNotEquals("client-id", saved.getId());

        assertFalse(
            saved.getCreationDate().before(beforeSaving)
        );

        assertFalse(
            saved.getCreationDate().after(new Date())
        );

        assertFalse(
            reviews.reviews().containsKey("client-id")
        );
    }

    /* ---------- AUTHENTICATION ---------- */

    @Test
    void saveReview_unauthenticatedUser_throwsAuthException() {
        AuthException thrown = assertThrows(
            AuthException.class,
            () -> manager.saveReview(compliantReview(), null)
        );

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
        assertTrue(reviews.reviews().isEmpty());
    }

    @Test
    void saveReview_unknownUser_throwsAuthException() {
        AuthException thrown = assertThrows(
            AuthException.class,
            () -> manager.saveReview(
                compliantReview(),
                "unknown@email.it"
            )
        );

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
        assertTrue(reviews.reviews().isEmpty());
    }

    /* ---------- VALIDATION ---------- */

    @Test
    void saveReview_nullReview_throwsReviewException() {
        ReviewException thrown = assertThrows(
            ReviewException.class,
            () -> manager.saveReview(null, MAIL)
        );

        assertEquals(
            List.of(ReviewError.INVALID_REVIEW),
            thrown.getErrors()
        );

        assertTrue(reviews.reviews().isEmpty());
    }

    @Test
    void saveReview_missingRating_throwsReviewException() {
        Review review = compliantReview();
        review.setRating(null);

        ReviewException thrown = assertThrows(
            ReviewException.class,
            () -> manager.saveReview(review, MAIL)
        );

        assertEquals(
            List.of(ReviewError.RATING_MISSING),
            thrown.getErrors()
        );

        assertTrue(reviews.reviews().isEmpty());
    }

    @Test
    void saveReview_invalidRating_throwsReviewException() {
        Review review = compliantReview();
        review.setRating(11);

        ReviewException thrown = assertThrows(
            ReviewException.class,
            () -> manager.saveReview(review, MAIL)
        );

        assertEquals(
            List.of(ReviewError.INVALID_RATING),
            thrown.getErrors()
        );

        assertTrue(reviews.reviews().isEmpty());
    }

    @Test
    void saveReview_multipleInvalidFields_returnsAllErrors() {
        Review review = new Review();

        ReviewException thrown = assertThrows(
            ReviewException.class,
            () -> manager.saveReview(review, MAIL)
        );

        assertEquals(
            List.of(
                ReviewError.INVALID_ADVERT,
                ReviewError.RATING_MISSING,
                ReviewError.COMMENT_MISSING
            ),
            thrown.getErrors()
        );

        assertTrue(reviews.reviews().isEmpty());
    }

    /* ---------- ADVERT AVAILABILITY ---------- */

    @Test
    void saveReview_unknownAdvert_throwsAdvertNotAvailable() {
        Review review = compliantReview();
        review.setAdvertId("unknown-advert");

        ReviewException thrown = assertThrows(
            ReviewException.class,
            () -> manager.saveReview(review, MAIL)
        );

        assertEquals(
            List.of(ReviewError.ADVERT_NOT_AVAILABLE),
            thrown.getErrors()
        );

        assertTrue(reviews.reviews().isEmpty());
    }

    /* ---------- TRANSACTION ---------- */

    @Test
    void saveReview_invalidReview_preservesPreviouslySavedReview()
            throws Exception {

        Review saved = manager.saveReview(compliantReview(), MAIL);

        Review invalid = compliantReview();
        invalid.setRating(-1);

        assertThrows(
            ReviewException.class,
            () -> manager.saveReview(invalid, MAIL)
        );

        assertEquals(1, reviews.reviews().size());
        assertNotNull(reviews.reviews().get(saved.getId()));
    }
}