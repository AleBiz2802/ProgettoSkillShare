package it.unibo.review;

import com.google.gwt.user.server.rpc.jakarta.AbstractRemoteServiceServlet;

import it.unibo.exchange.ExchangeRequest;
import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class ReviewServiceImplTest {

    private static final String MAIL = "a@b.it";
    private static final String EXCHANGE_ID = "exchange-1";

    private ReviewManager manager;
    private ReviewServiceImpl service;
    private HttpServletRequest request;
    private HttpSession session;

    private static void injectRequest(
            ReviewServiceImpl service,
            HttpServletRequest request) throws Exception {

        ThreadLocal<HttpServletRequest> perThreadRequest =
            new ThreadLocal<>();

        perThreadRequest.set(request);

        Field field = AbstractRemoteServiceServlet.class
            .getDeclaredField("perThreadRequest");

        field.setAccessible(true);
        field.set(service, perThreadRequest);
    }

    private void loginUser() {
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(anyString())).thenReturn(MAIL);
    }

    @BeforeEach
    void setUp() throws Exception {
        manager = mock(ReviewManager.class);
        request = mock(HttpServletRequest.class);
        session = mock(HttpSession.class);

        service = new ReviewServiceImpl(manager);

        injectRequest(service, request);
    }

    @Test
    void saveReview_authenticatedUser_delegatesToManager()
            throws Exception {

        loginUser();

        Review review = new Review();
        Review saved = new Review();

        when(manager.saveReview(review, EXCHANGE_ID,MAIL)).thenReturn(saved);

        assertSame(saved, service.saveReview(review,EXCHANGE_ID));

        verify(manager).saveReview(review, EXCHANGE_ID,MAIL);
    }

    @Test
    void saveReview_noSession_delegatesWithNullEmail()
            throws Exception {

        when(request.getSession(false)).thenReturn(null);

        Review review = new Review();

        service.saveReview(review,EXCHANGE_ID);

        verify(manager).saveReview(review,EXCHANGE_ID, null);
    }

    @Test
    void saveReview_invalidReview_propagatesReviewException()
            throws Exception {

        loginUser();

        Review review = new Review();

        when(manager.saveReview(review, EXCHANGE_ID,MAIL))
            .thenThrow(new ReviewException(
                List.of(ReviewError.RATING_MISSING)
            ));

        ReviewException thrown = assertThrows(
            ReviewException.class,
            () -> service.saveReview(review,EXCHANGE_ID)
        );

        assertEquals(
            List.of(ReviewError.RATING_MISSING),
            thrown.getErrors()
        );
    }

    @Test
    void saveReview_unauthenticatedUser_propagatesAuthException()
            throws Exception {

        when(request.getSession(false)).thenReturn(null);

        Review review = new Review();

        when(manager.saveReview(review, EXCHANGE_ID,null))
            .thenThrow(new AuthException(
                AuthError.NOT_AUTHENTICATED
            ));

        AuthException thrown = assertThrows(
            AuthException.class,
            () -> service.saveReview(review,EXCHANGE_ID)
        );

        assertEquals(
            AuthError.NOT_AUTHENTICATED,
            thrown.getError()
        );
    }
    /* ---------- GET REVIEWS BY ADVERT ---------- */

    @Test
    void getReviewsByAdvert_authenticatedUser_delegatesToManager()
            throws Exception {

        loginUser();

        String advertId = "advert-1";

        List<Review> expected = List.of(new Review());

        when(manager.getReviewsByAdvert(advertId, MAIL))
            .thenReturn(expected);

        assertSame(
            expected,
            service.getReviewsByAdvert(advertId)
        );

        verify(manager).getReviewsByAdvert(advertId, MAIL);
    }

    @Test
    void getReviewsByAdvert_reviewException_propagatesException()
            throws Exception {

        loginUser();

        String advertId = "unknown-advert";

        when(manager.getReviewsByAdvert(advertId, MAIL))
            .thenThrow(new ReviewException(
                List.of(ReviewError.ADVERT_NOT_AVAILABLE)
            ));

        ReviewException thrown = assertThrows(
            ReviewException.class,
            () -> service.getReviewsByAdvert(advertId)
        );

        assertEquals(
            List.of(ReviewError.ADVERT_NOT_AVAILABLE),
            thrown.getErrors()
        );
    }

    @Test
    void getReviewsByAdvert_noSession_delegatesWithNullEmail()
            throws Exception {

        when(request.getSession(false)).thenReturn(null);

        service.getReviewsByAdvert("advert-1");

        verify(manager).getReviewsByAdvert("advert-1", null);
    }
    /* ---------- GET REVIEW STATISTICS ---------- */

    @Test
    void getReviewStatistics_authenticatedUser_delegatesToManager()
            throws Exception {

        loginUser();

        String advertId = "advert-1";

        ReviewStatistics expected =
            new ReviewStatistics(7.5, 3, 1);

        when(manager.getReviewStatistics(advertId, MAIL))
            .thenReturn(expected);

        assertSame(
            expected,
            service.getReviewStatistics(advertId)
        );

        verify(manager).getReviewStatistics(advertId, MAIL);
    }

    @Test
    void getReviewStatistics_reviewException_propagatesException()
            throws Exception {

        loginUser();

        String advertId = "unknown-advert";

        when(manager.getReviewStatistics(advertId, MAIL))
            .thenThrow(new ReviewException(
                List.of(ReviewError.ADVERT_NOT_AVAILABLE)
            ));

        ReviewException thrown = assertThrows(
            ReviewException.class,
            () -> service.getReviewStatistics(advertId)
        );

        assertEquals(
            List.of(ReviewError.ADVERT_NOT_AVAILABLE),
            thrown.getErrors()
        );
    }

    @Test
    void getReviewStatistics_noSession_delegatesWithNullEmail()
            throws Exception {

        when(request.getSession(false)).thenReturn(null);

        service.getReviewStatistics("advert-1");

        verify(manager).getReviewStatistics("advert-1", null);
    }
    @Test
    void getPendingReviewRequests_authenticatedUser_returnsRequests()
            throws Exception {

        loginUser();

        List<ExchangeRequest> expected =
                List.of(new ExchangeRequest());

        when(manager.getPendingReviewRequests(MAIL))
            .thenReturn(expected);

        assertEquals(
            expected,
            service.getPendingReviewRequests()
        );

        verify(manager).getPendingReviewRequests(MAIL);
    }
    @Test
    void getPendingReviewRequests_noRequests_returnsEmptyList()
            throws Exception {

        loginUser();

        when(manager.getPendingReviewRequests(MAIL))
            .thenReturn(List.of());

        assertTrue(
            service.getPendingReviewRequests().isEmpty()
        );
    }
    @Test
    void getPendingReviewRequests_unauthenticatedUser_throwsAuthException()
            throws Exception {

        when(request.getSession(false)).thenReturn(null);

        when(manager.getPendingReviewRequests(null))
            .thenThrow(new AuthException(
                AuthError.NOT_AUTHENTICATED
            ));

        assertThrows(
            AuthException.class,
            () -> service.getPendingReviewRequests()
        );
    }
}