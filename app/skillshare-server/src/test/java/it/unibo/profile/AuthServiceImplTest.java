package it.unibo.profile;

import com.google.gwt.user.server.rpc.jakarta.AbstractRemoteServiceServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class AuthServiceImplTest {
    private static final String EMAIL = "prova@email.it";
    private static final String PWD = "prova123€";

    private AuthenticationManager authManager;
    private AuthServiceImpl authService;
    private Utente user;
    private HttpServletRequest request;
    private HttpSession currentSession;

    private HttpSession newSession() {
        HttpSession session = mock(HttpSession.class);
        Map<String, Object> sessionAttributes = new HashMap<>();

        // Quando viene chiamato setAttribute, memorizza gli attributi in sessionAttributes
        doAnswer(answer -> sessionAttributes.put(answer.getArgument(0), answer.getArgument(1)))
                .when(session).setAttribute(anyString(), any());
        // Quando viene chiamato getAttribute, restituisce il valore degli attributi memorizzati in sessionAttributes
        when(session.getAttribute(anyString()))
                .thenAnswer(answer -> sessionAttributes.get(answer.<String>getArgument(0)));
        // Quando viene chiamato invalidate, cancella gli attributi e imposta currentSession a null se la sessione corrisponde a quella corrente
        doAnswer(answer -> {
            sessionAttributes.clear();
            if (currentSession == session) currentSession = null;
            return null;
        }).when(session).invalidate();

        return session;
    }

    private static void injectRequest(AuthServiceImpl authService, HttpServletRequest request) throws Exception {
        ThreadLocal<HttpServletRequest> perThreadRequest = new ThreadLocal<>();
        perThreadRequest.set(request);
                                // Campo privato di AbstractRemoteServiceServlet (perThreadRequest)
        Field field = AbstractRemoteServiceServlet.class.getDeclaredField("perThreadRequest");
        field.setAccessible(true);  // Rende il campo accessibile anche se è privato
        field.set(authService, perThreadRequest);
    }

    @BeforeEach
    void setUp() throws Exception {
        authManager = mock(AuthenticationManager.class);
        request = mock(HttpServletRequest.class);
        currentSession = null;
        user = new Utente(EMAIL);

        when(request.getSession(false)).thenAnswer(inv -> currentSession);
        when(request.getSession(true)).thenAnswer(inv -> {
            if (currentSession == null) currentSession = newSession();
            return currentSession;
        });

        authService = new AuthServiceImpl(mock(RegistrationManager.class), authManager);
        injectRequest(authService, request);
    }

    @Test
    void login_validCredentials_storesUserInSession() throws AuthException {
        when(authManager.login(EMAIL, PWD)).thenReturn(user);

        Utente result = authService.login(EMAIL, PWD);

        assertSame(user, result);
        assertSame(user, authService.currentUser());
    }

    @Test
    void completaPrimoAccesso_afterLogin_updatesUser() throws AuthException {
        when(authManager.login(EMAIL, PWD)).thenReturn(user);

        authService.login(EMAIL, PWD);

        assertTrue(user.getPrimoAccesso());

        authService.aggiornaPrimoAccesso();

        verify(authManager).aggiornaPrimoAccesso(EMAIL);
        assertFalse(user.getPrimoAccesso());
    }

    /** Verifica che il primo accesso non possa essere aggiornato senza una sessione attiva. */
    @Test
    void aggiornaPrimoAccesso_noSession_throwsAuthException() {
        AuthException exception = assertThrows(
                AuthException.class,
                () -> authService.aggiornaPrimoAccesso()
        );

        assertEquals(AuthError.NOT_AUTHENTICATED, exception.getError());
        verifyNoInteractions(authManager);
    }


    @Test
    void login_invalidCredentials_throwsAuthExceptionWithNoSession() throws AuthException {
        when(authManager.login(EMAIL, PWD)).thenThrow(new AuthException(AuthError.INVALID_CREDENTIALS));

        AuthException ae = assertThrows(AuthException.class, () -> authService.login(EMAIL, PWD));

        assertEquals(AuthError.INVALID_CREDENTIALS, ae.getError());
        verify(request, never()).getSession(true);
        assertNull(currentSession);
    }
    @Test
    void login_existingSession_replacesPreviousSession() throws AuthException {
        when(authManager.login(EMAIL, PWD)).thenReturn(user);
        authService.login(EMAIL, PWD);
        HttpSession previousSession = currentSession;

        authService.login(EMAIL, PWD);

        verify(previousSession).invalidate();
        assertNotSame(previousSession, currentSession);
        assertSame(user, authService.currentUser());
    }
    @Test
    void currentUser_noSession_returnsNull() {
        assertNull(authService.currentUser());
    }
    @Test
    void logout_afterLogin_invalidatesSessionAndForgetsUser() throws AuthException {
        when(authManager.login(EMAIL, PWD)).thenReturn(user);
        authService.login(EMAIL, PWD);
        HttpSession session = currentSession;

        authService.logout(); // variazione della sessione

        verify(session).invalidate();
        assertNull(authService.currentUser());
    }
    @Test
    void logout_noSession_doesNothing() {
        assertDoesNotThrow(() -> authService.logout());

        verify(request, never()).getSession(true);
    }
}
