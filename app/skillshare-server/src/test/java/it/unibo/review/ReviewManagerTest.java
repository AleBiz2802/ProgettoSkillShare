package it.unibo.review;

import it.unibo.adv.Advert;
import it.unibo.adv.TimeSlot;
import it.unibo.adv.Weekday;
import it.unibo.adv.AdvRepository;
import it.unibo.database.DatabaseCore;
import it.unibo.database.DatabaseTransactionRunner;
import it.unibo.exchange.ExchangeRequest;
import it.unibo.exchange.ExchangeRequestRepository;
import it.unibo.exchange.ExchangeRequestUpdate;
import it.unibo.exchange.UpdateReason;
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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ReviewManagerTest {

    private static final String MAIL = "a@b.it";
    private static final String USERNAME = "username";
    private static final String ADVERT_ID = "adv-1";
    private static final String EXCHANGE_ID = "exchange-1";
    

    private AdvRepository adverts;
    private UserRepository users;
    private ReviewRepository reviews;
    private ReviewManager manager;
    private ExchangeRequestRepository exchanges;

    /** Salva una recensione associata a uno scambio distinto. */
    private Review saveReviewWithRating(int rating) throws Exception {

        String exchangeId = UUID.randomUUID().toString();

        registerExchange(exchangeId);
        DatabaseCore.commit();

        Review review = compliantReview();
        review.setRating(rating);

        return manager.saveReview(review, exchangeId, MAIL);
    }

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();

        adverts = new AdvRepository();
        users = new UserRepository();
        reviews = new ReviewRepository();
        exchanges = new ExchangeRequestRepository();

        manager = new ReviewManager(
            adverts,
            users,
            reviews,
            new DatabaseTransactionRunner(),
            exchanges
        );

        registerUser();
        registerAdvert();
        registerExchange(EXCHANGE_ID);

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

    /** Salva uno scambio valido utilizzato nei test. */
    private void registerExchange(String exchangeId) {

        ExchangeRequest exchange = new ExchangeRequest();

        exchange.setId(exchangeId);
        exchange.setAdvertId(ADVERT_ID);
        exchange.setStudentUsername(USERNAME);
        exchange.setTeacherUsername("altroAutore");
        exchange.setLessonDate("2026-11-02");

        exchange.setTimeSlot(new TimeSlot(Weekday.MONDAY, 600, 660));

        exchange.record(new ExchangeRequestUpdate(new Date(),UpdateReason.ACCEPTED));

        exchange.setReviewed(false);
        exchanges.saveRequest(exchange);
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
        Review saved = manager.saveReview(compliantReview(),EXCHANGE_ID, MAIL);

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

        Review saved = manager.saveReview(review,EXCHANGE_ID, MAIL);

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
            () -> manager.saveReview(compliantReview(), EXCHANGE_ID,null)
        );

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
        assertTrue(reviews.reviews().isEmpty());
    }

    @Test
    void saveReview_unknownUser_throwsAuthException() {
        AuthException thrown = assertThrows(
            AuthException.class,
            () -> manager.saveReview(compliantReview(),EXCHANGE_ID,"unknown@email.it"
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
            () -> manager.saveReview(null,EXCHANGE_ID, MAIL)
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
            () -> manager.saveReview(review, EXCHANGE_ID,MAIL)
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
            () -> manager.saveReview(review, EXCHANGE_ID,MAIL)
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
            () -> manager.saveReview(review,EXCHANGE_ID, MAIL)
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
            () -> manager.saveReview(review, EXCHANGE_ID,MAIL)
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

        Review saved = manager.saveReview(compliantReview(),EXCHANGE_ID, MAIL);

        Review invalid = compliantReview();
        invalid.setRating(-1);

        assertThrows(
            ReviewException.class,
            () -> manager.saveReview(invalid,EXCHANGE_ID, MAIL)
        );

        assertEquals(1, reviews.reviews().size());
        assertNotNull(reviews.reviews().get(saved.getId()));
    }

    /* ---------- GET REVIEWS BY ADVERT ---------- */

    @Test
    void getReviewsByAdvert_existingReviews_returnsReviews()
            throws Exception {

        saveReviewWithRating(8);
        saveReviewWithRating(4);

        List<Review> result =
            manager.getReviewsByAdvert(ADVERT_ID, MAIL);

        assertEquals(2, result.size());

        assertTrue(result.stream().allMatch(
            r -> ADVERT_ID.equals(r.getAdvertId())
        ));
    }

    @Test
    void getReviewsByAdvert_noReviews_returnsEmptyList()
            throws Exception {

        assertTrue(
            manager.getReviewsByAdvert(ADVERT_ID, MAIL).isEmpty()
        );
    }

    @Test
    void getReviewsByAdvert_invalidAdvertId_throwsReviewException() {
        ReviewException thrown = assertThrows(
            ReviewException.class,
            () -> manager.getReviewsByAdvert(null, MAIL)
        );

        assertEquals(
            List.of(ReviewError.INVALID_ADVERT),
            thrown.getErrors()
        );
    }

    @Test
    void getReviewsByAdvert_unknownAdvert_throwsReviewException() {
        ReviewException thrown = assertThrows(
            ReviewException.class,
            () -> manager.getReviewsByAdvert("unknown-advert", MAIL)
        );

        assertEquals(
            List.of(ReviewError.ADVERT_NOT_AVAILABLE),
            thrown.getErrors()
        );
    }

    @Test
    void getReviewsByAdvert_unauthenticatedUser_throwsAuthException() {
        assertThrows(
            AuthException.class,
            () -> manager.getReviewsByAdvert(ADVERT_ID, null)
        );
    }
    /* ---------- GET REVIEW STATISTICS ---------- */

    @Test
    void getReviewStatistics_noReviews_returnsZeroValues()
            throws Exception {

        ReviewStatistics statistics =
            manager.getReviewStatistics(ADVERT_ID, MAIL);

        assertEquals(0.0, statistics.getAvgRating(), 0.001);
        assertEquals(0, statistics.getPositiveCount());
        assertEquals(0, statistics.getNegativeCount());
    }

    @Test
    void getReviewStatistics_singleReview_returnsCorrectStatistics()
            throws Exception {

        saveReviewWithRating(8);

        ReviewStatistics statistics =
            manager.getReviewStatistics(ADVERT_ID, MAIL);

        assertEquals(8.0, statistics.getAvgRating(), 0.001);
        assertEquals(1, statistics.getPositiveCount());
        assertEquals(0, statistics.getNegativeCount());
    }

    @Test
    void getReviewStatistics_multipleReviews_returnsCorrectStatistics()
            throws Exception {

        saveReviewWithRating(8);
        saveReviewWithRating(10);
        saveReviewWithRating(4);
        saveReviewWithRating(5);
        saveReviewWithRating(9);

        ReviewStatistics statistics =
            manager.getReviewStatistics(ADVERT_ID, MAIL);

        assertEquals(7.2, statistics.getAvgRating(), 0.001);
        assertEquals(3, statistics.getPositiveCount());
        assertEquals(2, statistics.getNegativeCount());
    }

    @Test
    void getReviewStatistics_boundaryRatings_classifiesCorrectly()
            throws Exception {

        saveReviewWithRating(0);
        saveReviewWithRating(5);
        saveReviewWithRating(6);
        saveReviewWithRating(10);

        ReviewStatistics statistics =
            manager.getReviewStatistics(ADVERT_ID, MAIL);

        assertEquals(5.25, statistics.getAvgRating(), 0.001);
        assertEquals(2, statistics.getPositiveCount());
        assertEquals(2, statistics.getNegativeCount());
    }

    @Test
    void getReviewStatistics_newReview_updatesStatistics()
            throws Exception {

        saveReviewWithRating(10);

        ReviewStatistics before =
            manager.getReviewStatistics(ADVERT_ID, MAIL);

        assertEquals(10.0, before.getAvgRating(), 0.001);
        assertEquals(1, before.getPositiveCount());
        assertEquals(0, before.getNegativeCount());

        saveReviewWithRating(4);

        ReviewStatistics after =
            manager.getReviewStatistics(ADVERT_ID, MAIL);

        assertEquals(7.0, after.getAvgRating(), 0.001);
        assertEquals(1, after.getPositiveCount());
        assertEquals(1, after.getNegativeCount());
    }

    @Test
    void getReviewStatistics_unknownAdvert_throwsReviewException() {
        ReviewException thrown = assertThrows(
            ReviewException.class,
            () -> manager.getReviewStatistics("unknown-advert", MAIL)
        );

        assertEquals(
            List.of(ReviewError.ADVERT_NOT_AVAILABLE),
            thrown.getErrors()
        );
    }

    @Test
    void getReviewStatistics_unauthenticatedUser_throwsAuthException() {
        assertThrows(
            AuthException.class,
            () -> manager.getReviewStatistics(ADVERT_ID, null)
        );
    }

    @Test
    void saveReview_validExchange_marksExchangeAsReviewed()
            throws Exception {

        manager.saveReview(
            compliantReview(),
            EXCHANGE_ID,
            MAIL
        );

        ExchangeRequest stored =
            exchanges.findRequestById(EXCHANGE_ID);

        assertTrue(stored.isReviewed());

        assertEquals(1, reviews.reviews().size());
    }
    @Test
    void saveReview_alreadyReviewedExchange_throwsReviewException()
            throws Exception {

        manager.saveReview(
            compliantReview(),
            EXCHANGE_ID,
            MAIL
        );

        ReviewException thrown = assertThrows(
            ReviewException.class,
            () -> manager.saveReview(
                compliantReview(),
                EXCHANGE_ID,
                MAIL
            )
        );

        assertEquals(
            List.of(ReviewError.EXCHANGE_ALREADY_REVIEWED),
            thrown.getErrors()
        );

        assertEquals(1, reviews.reviews().size());
    }
    @Test
    void saveReview_unknownExchange_throwsReviewException() {

        ReviewException thrown = assertThrows(
            ReviewException.class,
            () -> manager.saveReview(
                compliantReview(),
                "unknown-exchange",
                MAIL
            )
        );

        assertEquals(
            List.of(ReviewError.EXCHANGE_NOT_FOUND),
            thrown.getErrors()
        );

        assertTrue(reviews.reviews().isEmpty());
    }
    @Test
    void saveReview_unauthorizedUser_throwsReviewException() {

        ExchangeRequest exchange =
            exchanges.findRequestById(EXCHANGE_ID);

        exchange.setStudentUsername("altroStudente");

        exchanges.updateRequest(exchange);
        DatabaseCore.commit();

        ReviewException thrown = assertThrows(
            ReviewException.class,
            () -> manager.saveReview(
                compliantReview(),
                EXCHANGE_ID,
                MAIL
            )
        );

        assertEquals(
            List.of(ReviewError.EXCHANGE_NOT_AUTHORIZED),
            thrown.getErrors()
        );

        assertTrue(reviews.reviews().isEmpty());

        assertFalse(
            exchanges.findRequestById(EXCHANGE_ID).isReviewed()
        );
    }
    @Test
    void saveReview_invalidReview_doesNotMarkExchangeAsReviewed() {

        Review review = compliantReview();
        review.setRating(-1);

        assertThrows(
            ReviewException.class,
            () -> manager.saveReview(
                review,
                EXCHANGE_ID,
                MAIL
            )
        );

        assertFalse(
            exchanges.findRequestById(EXCHANGE_ID).isReviewed()
        );

        assertTrue(reviews.reviews().isEmpty());
    }
    @Test
    void saveReview_futureLesson_throwsReviewException() {

        ExchangeRequest exchange =
                exchanges.findRequestById(EXCHANGE_ID);

        exchange.setLessonDate("2099-12-07");
        exchange.setTimeSlot(
            new TimeSlot(Weekday.MONDAY, 600, 660)
        );

        exchanges.updateRequest(exchange);
        DatabaseCore.commit();

        ReviewException thrown = assertThrows(
            ReviewException.class,
            () -> manager.saveReview(
                compliantReview(), EXCHANGE_ID, MAIL
            )
        );

        assertEquals(
            List.of(ReviewError.EXCHANGE_NOT_REVIEWABLE_YET),
            thrown.getErrors()
        );

        assertTrue(reviews.reviews().isEmpty());

        assertFalse(
            exchanges.findRequestById(EXCHANGE_ID).isReviewed()
        );
    }
    @Test
    void saveReview_cancelledExchange_throwsReviewException() {

        ExchangeRequest exchange =
                exchanges.findRequestById(EXCHANGE_ID);

        exchange.record(
            new ExchangeRequestUpdate(
                new Date(),
                UpdateReason.REJECTED
            )
        );

        exchanges.updateRequest(exchange);
        DatabaseCore.commit();

        ReviewException thrown = assertThrows(
            ReviewException.class,
            () -> manager.saveReview(
                compliantReview(), EXCHANGE_ID, MAIL
            )
        );

        assertEquals(
            List.of(ReviewError.EXCHANGE_NOT_ACCEPTED),
            thrown.getErrors()
        );

        assertTrue(reviews.reviews().isEmpty());

        assertFalse(
            exchanges.findRequestById(EXCHANGE_ID).isReviewed()
        );
    }

    @Test
    void getPendingReviewRequests_eligibleExchange_returnsExchange()
            throws Exception {

        List<ExchangeRequest> result =
                manager.getPendingReviewRequests(MAIL);

        assertEquals(1, result.size());
        assertEquals(EXCHANGE_ID, result.get(0).getId());
    }
    @Test
    void getPendingReviewRequests_reviewedExchange_returnsEmptyList()
            throws Exception {

        manager.saveReview(compliantReview(), EXCHANGE_ID, MAIL);

        assertTrue(
            manager.getPendingReviewRequests(MAIL).isEmpty()
        );
    }
    @Test
    void getPendingReviewRequests_teacher_returnsEmptyList()
            throws Exception {

        ExchangeRequest exchange =
                exchanges.findRequestById(EXCHANGE_ID);

        exchange.setStudentUsername("altroStudente");
        exchange.setTeacherUsername(USERNAME);

        exchanges.updateRequest(exchange);
        DatabaseCore.commit();

        assertTrue(
            manager.getPendingReviewRequests(MAIL).isEmpty()
        );
    }
    @Test
    void getPendingReviewRequests_cancelledExchange_returnsEmptyList()
            throws Exception {

        ExchangeRequest exchange =
                exchanges.findRequestById(EXCHANGE_ID);

        exchange.record(
            new ExchangeRequestUpdate(
                new Date(),
                UpdateReason.REJECTED
            )
        );

        exchanges.updateRequest(exchange);
        DatabaseCore.commit();

        assertTrue(
            manager.getPendingReviewRequests(MAIL).isEmpty()
        );
    }
    @Test
    void getPendingReviewRequests_futureLesson_returnsEmptyList()
            throws Exception {

        ExchangeRequest exchange =
                exchanges.findRequestById(EXCHANGE_ID);

        exchange.setLessonDate("2099-12-07");
        exchange.setTimeSlot(
            new TimeSlot(Weekday.MONDAY, 600, 660)
        );

        exchanges.updateRequest(exchange);
        DatabaseCore.commit();

        assertTrue(
            manager.getPendingReviewRequests(MAIL).isEmpty()
        );
    }
    @Test
    void getPendingReviewRequests_multipleExchanges_returnsAll()
            throws Exception {

        registerExchange("exchange-2");
        registerExchange("exchange-3");

        DatabaseCore.commit();

        assertEquals(
            3,
            manager.getPendingReviewRequests(MAIL).size()
        );
    }
    @Test
    void getPendingReviewRequests_mixedExchanges_returnsUnreviewed()
            throws Exception {

        registerExchange("exchange-2");
        DatabaseCore.commit();

        manager.saveReview(compliantReview(), EXCHANGE_ID, MAIL);

        List<ExchangeRequest> result =
                manager.getPendingReviewRequests(MAIL);

        assertEquals(1, result.size());
        assertEquals("exchange-2", result.get(0).getId());
    }
    @Test
    void getPendingReviewRequests_unauthenticatedUser_throwsAuthException() {

        assertThrows(
            AuthException.class,
            () -> manager.getPendingReviewRequests(null)
        );
    }
}