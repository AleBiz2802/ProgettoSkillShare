package it.unibo.profile;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class UserSessionTest {
    private static final String EMAIL = "prova@email.it";
    private HttpServletRequest request;
    private HttpSession session;

    @BeforeEach
    void setUp() {
        request = mock(HttpServletRequest.class);
        session = mock(HttpSession.class);
        Map<String, Object> attributes = new HashMap<>();

        doAnswer(answer -> attributes
                .put(answer.getArgument(0), answer.getArgument(1)))
                .when(session).setAttribute(anyString(), any());
        when(session.getAttribute(anyString()))
                .thenAnswer(answer -> attributes.get(answer.<String>getArgument(0)));
    }
    @Test
    void getEmail_afterSetEmail_returnsEmail() {
        when(request.getSession(false)).thenReturn(session);
        UserSession.setEmail(session, EMAIL);
        assertEquals(EMAIL, UserSession.getEmail(request));
    }
    @Test
    void getEmail_noSession_returnsNull() {
        when(request.getSession(false)).thenReturn(null);
        assertNull(UserSession.getEmail(request));
    }
    @Test
    void getEmail_sessionWithoutEmail_returnsNull() {
        when(request.getSession(false)).thenReturn(session);
        assertNull(UserSession.getEmail(request));
    }
}
