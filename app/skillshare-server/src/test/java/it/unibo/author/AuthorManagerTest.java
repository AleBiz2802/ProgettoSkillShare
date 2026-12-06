package it.unibo.author;

import it.unibo.adv.*;
import it.unibo.exchange.*;
import it.unibo.profile.User;
import it.unibo.profile.UserRepository;
import it.unibo.review.Review;
import it.unibo.review.ReviewInterface;
import it.unibo.skill.Tag;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthorManagerTest {

    private UserRepository users;
    private AdvInterface adverts;
    private ReviewInterface reviews;
    private ExchangeRequestRepository requests;
    private AdvArchiveInterface archive;

    private AuthorManager manager;

    private static final String AUTHOR = "autore";

    private Advert createAdvert(String id) {
        Advert advert = new Advert();

        advert.setId(id);
        advert.setAuthor(AUTHOR);
        advert.setTitle("Lezioni di Java");

        return advert;
    }

    private Review createReview(String advertId, int rating) {
        return new Review(
            advertId,
            rating,
            "Commento di prova",
            new Date()
        );
    }
    private ExchangeRequest createRequest(String advertId,String teacher,LocalDate date) {

        ExchangeRequest request = new ExchangeRequest();

        request.setAdvertId(advertId);
        request.setTeacherUsername(teacher);
        request.setStudentUsername("studente");

        request.record(new ExchangeRequestUpdate(
            new Date(),
            UpdateReason.ACCEPTED
        ));

        request.setLessonDate(date.toString());

        request.setTimeSlot(new TimeSlot(
            Lesson.weekdayOf(date.toString()),
            600,
            660
        ));

        request.setOfferedSkills(List.of(new Tag("Inglese")));

        return request;
    }

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        adverts = mock(AdvInterface.class);
        reviews = mock(ReviewInterface.class);
        requests = mock(ExchangeRequestRepository.class);
        archive = mock(AdvArchiveInterface.class);

        manager = new AuthorManager(
            users, adverts, reviews, requests, archive
        );

        User user = new User("autore@email.it");
        user.setUsername(AUTHOR);

        when(users.findByUsername(AUTHOR)).thenReturn(user);
    }

    @Test
    void getAuthorInfo_mixedReviews_returnsCorrectScore()
            throws AuthorException {

        Advert advert = createAdvert("adv-1");

        when(archive.getAllAdvertsByAuthor(AUTHOR))
            .thenReturn(List.of(advert));

        when(reviews.getReviewsByAdvert("adv-1"))
            .thenReturn(List.of(
                createReview("adv-1", 8),
                createReview("adv-1", 6),
                createReview("adv-1", 10),
                createReview("adv-1", 5)
            ));

        AuthorProfile profile = manager.getAuthorInfo(AUTHOR);

        assertEquals(0.75, profile.getScore(), 0.0001);
    }
    @Test
    void getAuthorInfo_onlyPositiveReviews_returnsOne()
            throws AuthorException {

        when(archive.getAllAdvertsByAuthor(AUTHOR))
            .thenReturn(List.of(createAdvert("adv-1")));

        when(reviews.getReviewsByAdvert("adv-1"))
            .thenReturn(List.of(
                createReview("adv-1", 6),
                createReview("adv-1", 10)
            ));

        assertEquals(
            1.0,
            manager.getAuthorInfo(AUTHOR).getScore(),
            0.0001
        );
    }
    @Test
    void getAuthorInfo_onlyNegativeReviews_returnsZero()
            throws AuthorException {

        when(archive.getAllAdvertsByAuthor(AUTHOR))
            .thenReturn(List.of(createAdvert("adv-1")));

        when(reviews.getReviewsByAdvert("adv-1"))
            .thenReturn(List.of(
                createReview("adv-1", 0),
                createReview("adv-1", 5)
            ));

        assertEquals(
            0.0,
            manager.getAuthorInfo(AUTHOR).getScore(),
            0.0001
        );
    }
    @Test
    void getAuthorInfo_noReviews_returnsNullScore()
            throws AuthorException {

        when(archive.getAllAdvertsByAuthor(AUTHOR))
            .thenReturn(List.of(createAdvert("adv-1")));

        when(reviews.getReviewsByAdvert("adv-1"))
            .thenReturn(List.of());

        assertNull(manager.getAuthorInfo(AUTHOR).getScore());
    }
    @Test
    void getAuthorInfo_noAdverts_returnsNullScore()
            throws AuthorException {

        when(archive.getAllAdvertsByAuthor(AUTHOR))
            .thenReturn(List.of());

        assertNull(manager.getAuthorInfo(AUTHOR).getScore());

        verifyNoInteractions(reviews);
    }
    @Test
    void getAuthorInfo_multipleAdverts_aggregatesAllReviews()
            throws AuthorException {

        Advert first = createAdvert("adv-1");
        Advert second = createAdvert("adv-2");

        second.setStatus(AdvertStatus.REMOVED);

        when(archive.getAllAdvertsByAuthor(AUTHOR))
            .thenReturn(List.of(first, second));

        when(reviews.getReviewsByAdvert("adv-1"))
            .thenReturn(List.of(
                createReview("adv-1", 10),
                createReview("adv-1", 8),
                createReview("adv-1", 7)
            ));

        when(reviews.getReviewsByAdvert("adv-2"))
            .thenReturn(List.of(
                createReview("adv-2", 4)
            ));

        assertEquals(
            0.75,
            manager.getAuthorInfo(AUTHOR).getScore(),
            0.0001
        );
    }
    @Test
    void getAuthorInfo_unknownAuthor_throwsAuthorException() {

        when(users.findByUsername("unknown"))
            .thenReturn(null);

        AuthorException thrown = assertThrows(
            AuthorException.class,
            () -> manager.getAuthorInfo("unknown")
        );

        assertEquals(
            AuthorError.AUTHOR_NOT_FOUND,
            thrown.getError()
        );
    }
    @Test
    void getExchangeHistory_completedExchange_returnsHistory()
            throws AuthorException {

        ExchangeRequest request = createRequest(
            "adv-1",
            AUTHOR,
            LocalDate.now().minusDays(1)
        );

        when(requests.findAcceptedRequestsByUser(AUTHOR))
            .thenReturn(List.of(request));

        when(archive.searchAnyAdvertById("adv-1"))
            .thenReturn(createAdvert("adv-1"));

        List<ExchangeHistoryEvent> history =
            manager.getExchangeHistory(AUTHOR);

        assertEquals(1, history.size());

        assertEquals(
            "Lezioni di Java",
            history.get(0).getAdvTitle()
        );

        assertEquals(
            "Inglese",
            history.get(0).getSkills().get(0).getName()
        );
    }
    @Test
    void getExchangeHistory_multipleCompletedExchanges_returnsAll()
            throws AuthorException {

        ExchangeRequest first = createRequest(
            "adv-1", AUTHOR, LocalDate.now().minusDays(2)
        );

        ExchangeRequest second = createRequest(
            "adv-2", AUTHOR, LocalDate.now().minusDays(1)
        );

        when(requests.findAcceptedRequestsByUser(AUTHOR))
            .thenReturn(List.of(first, second));

        when(archive.searchAnyAdvertById("adv-1"))
            .thenReturn(createAdvert("adv-1"));

        when(archive.searchAnyAdvertById("adv-2"))
            .thenReturn(createAdvert("adv-2"));

        assertEquals(
            2,
            manager.getExchangeHistory(AUTHOR).size()
        );
    }
    @Test
    void getExchangeHistory_noExchanges_returnsEmptyList()
            throws AuthorException {

        when(requests.findAcceptedRequestsByUser(AUTHOR))
            .thenReturn(List.of());

        assertTrue(
            manager.getExchangeHistory(AUTHOR).isEmpty()
        );

        verifyNoInteractions(archive);
    }
    @Test
    void getExchangeHistory_futureExchange_isExcluded()
            throws AuthorException {

        ExchangeRequest request = createRequest(
            "adv-1",
            AUTHOR,
            LocalDate.now().plusDays(1)
        );

        when(requests.findAcceptedRequestsByUser(AUTHOR))
            .thenReturn(List.of(request));

        assertTrue(
            manager.getExchangeHistory(AUTHOR).isEmpty()
        );

        verifyNoInteractions(archive);
    }
    @Test
    void getExchangeHistory_authorIsStudent_isExcluded()
            throws AuthorException {

        ExchangeRequest request = createRequest(
            "adv-1",
            "otherTeacher",
            LocalDate.now().minusDays(1)
        );

        request.setStudentUsername(AUTHOR);

        when(requests.findAcceptedRequestsByUser(AUTHOR))
            .thenReturn(List.of(request));

        assertTrue(
            manager.getExchangeHistory(AUTHOR).isEmpty()
        );

        verifyNoInteractions(archive);
    }
    @Test
    void getExchangeHistory_removedAdvert_isIncluded()
            throws AuthorException {

        ExchangeRequest request = createRequest(
            "adv-1",
            AUTHOR,
            LocalDate.now().minusDays(1)
        );

        Advert advert = createAdvert("adv-1");
        advert.setStatus(AdvertStatus.REMOVED);

        when(requests.findAcceptedRequestsByUser(AUTHOR))
            .thenReturn(List.of(request));

        when(archive.searchAnyAdvertById("adv-1"))
            .thenReturn(advert);

        List<ExchangeHistoryEvent> history =
            manager.getExchangeHistory(AUTHOR);

        assertEquals(1, history.size());

        assertEquals(
            advert.getTitle(),
            history.get(0).getAdvTitle()
        );
    }
    @Test
    void getExchangeHistory_missingAdvert_isSkipped()
            throws AuthorException {

        ExchangeRequest request = createRequest(
            "adv-1",
            AUTHOR,
            LocalDate.now().minusDays(1)
        );

        when(requests.findAcceptedRequestsByUser(AUTHOR))
            .thenReturn(List.of(request));

        when(archive.searchAnyAdvertById("adv-1"))
            .thenReturn(null);

        assertTrue(
            manager.getExchangeHistory(AUTHOR).isEmpty()
        );
    }
    @Test
    void getExchangeHistory_unknownAuthor_throwsAuthorException() {

        when(users.findByUsername("unknown"))
            .thenReturn(null);

        AuthorException thrown = assertThrows(
            AuthorException.class,
            () -> manager.getExchangeHistory("unknown")
        );

        assertEquals(
            AuthorError.AUTHOR_NOT_FOUND,
            thrown.getError()
        );

        verifyNoInteractions(requests);
    }
    @Test
    void getExchangeHistory_missingLesson_isExcluded()
            throws AuthorException {

        ExchangeRequest request = createRequest(
            "adv-1",
            AUTHOR,
            LocalDate.now().minusDays(1)
        );

        request.setTimeSlot(null);

        when(requests.findAcceptedRequestsByUser(AUTHOR))
            .thenReturn(List.of(request));

        assertTrue(
            manager.getExchangeHistory(AUTHOR).isEmpty()
        );

        verifyNoInteractions(archive);
    }
}