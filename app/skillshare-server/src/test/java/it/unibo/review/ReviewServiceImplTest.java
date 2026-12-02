package it.unibo.review;

import com.google.gwt.user.server.rpc.jakarta.AbstractRemoteServiceServlet;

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

        when(manager.saveReview(review, MAIL)).thenReturn(saved);

        assertSame(saved, service.saveReview(review));

        verify(manager).saveReview(review, MAIL);
    }

    @Test
    void saveReview_noSession_delegatesWithNullEmail()
            throws Exception {

        when(request.getSession(false)).thenReturn(null);

        Review review = new Review();

        service.saveReview(review);

        verify(manager).saveReview(review, null);
    }

    @Test
    void saveReview_invalidReview_propagatesReviewException()
            throws Exception {

        loginUser();

        Review review = new Review();

        when(manager.saveReview(review, MAIL))
            .thenThrow(new ReviewException(
                List.of(ReviewError.RATING_MISSING)
            ));

        ReviewException thrown = assertThrows(
            ReviewException.class,
            () -> service.saveReview(review)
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

        when(manager.saveReview(review, null))
            .thenThrow(new AuthException(
                AuthError.NOT_AUTHENTICATED
            ));

        AuthException thrown = assertThrows(
            AuthException.class,
            () -> service.saveReview(review)
        );

        assertEquals(
            AuthError.NOT_AUTHENTICATED,
            thrown.getError()
        );
    }
}