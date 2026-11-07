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

class PersonalizationServiceImplTest {
    private static final String EMAIL = "prova@email.it";
    private static final String PWD_HASH = "hash";

    private PersonalizationManager personalizationManager;
    private UserAuthRepository userRepository;
    private PersonalizationServiceImpl personalizationService;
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
    private static void injectRequest(PersonalizationServiceImpl personalizationService, HttpServletRequest request) throws Exception {
        ThreadLocal<HttpServletRequest> perThreadRequest = new ThreadLocal<>();
        perThreadRequest.set(request);
                                // Campo privato di AbstractRemoteServiceServlet (perThreadRequest)
        Field field = AbstractRemoteServiceServlet.class.getDeclaredField("perThreadRequest");
        field.setAccessible(true);  // Rende il campo accessibile anche se è privato
        field.set(personalizationService, perThreadRequest);
    }
    private void loginUser(Utente loggedUser) {
        currentSession = newSession();
        UserSession.setEmail(currentSession, loggedUser.getEmail());
        when(userRepository.getProfile(loggedUser.getEmail())).thenReturn(loggedUser);
    }

    @BeforeEach
    void setUp() throws Exception {
        personalizationManager = mock(PersonalizationManager.class);
        userRepository = mock(UserAuthRepository.class);
        request = mock(HttpServletRequest.class);
        currentSession = null;
        user = new Utente(EMAIL);

        when(request.getSession(false)).thenAnswer(inv -> currentSession);

        personalizationService = new PersonalizationServiceImpl(personalizationManager, userRepository);
        injectRequest(personalizationService, request);
    }
    @Test
    void aggiornaUtente_nullUser_returnsFalse() {
        boolean result = personalizationService.aggiornaUtente(null);
        assertFalse(result);
        verifyNoInteractions(personalizationManager);
    }
    @Test
    void aggiornaUtente_noSession_returnsFalse() {
        boolean result = personalizationService.aggiornaUtente(user);
        assertFalse(result);
        verifyNoInteractions(personalizationManager);
    }
    @Test
    void aggiornaUtente_sessionWithoutEmail_returnsFalse() {
        currentSession = newSession();
        boolean result = personalizationService.aggiornaUtente(user);
        assertFalse(result);
        verifyNoInteractions(personalizationManager);
    }
    @Test
    void aggiornaUtente_userNoLongerExists_returnsFalse() {
        UserSession.setEmail(newSession(), EMAIL);
        when(userRepository.getProfile(EMAIL)).thenReturn(null); // Simula che l'utente non esista più nel repository

        assertFalse(personalizationService.aggiornaUtente(user));
        verifyNoInteractions(personalizationManager);
    }
    @Test
    void aggiornaUtente_validSession_callsManagerWithRepositoryProfile() {
        loginUser(user);
        when(personalizationManager.aggiornaUtente(user, user))
            .thenReturn(true);
        boolean result = personalizationService.aggiornaUtente(user);
        assertTrue(result);
    }
    @Test
    void aggiornaDatiProfilo_noSession_returnsFalse() {
        boolean result = personalizationService.aggiornaDatiProfilo(user);
        assertFalse(result);
        verifyNoInteractions(personalizationManager);
    }
    @Test
    void aggiornaDatiProfilo_sessionWithoutEmail_returnsFalse() {
        currentSession = newSession();
        boolean result = personalizationService.aggiornaDatiProfilo(user);
        assertFalse(result);
        verifyNoInteractions(personalizationManager);
    }
    @Test
    void aggiornaDatiProfilo_userNoLongerExists_returnsFalse() {
        UserSession.setEmail(newSession(), EMAIL);
        when(userRepository.getProfile(EMAIL)).thenReturn(null);

        assertFalse(personalizationService.aggiornaDatiProfilo(user));
        verifyNoInteractions(personalizationManager);
    }
    @Test
    void aggiornaDatiProfilo_validSession_callsManager() {
        loginUser(user);
        when(personalizationManager.aggiornaDatiProfilo(user, user))
                .thenReturn(true);
        when(userRepository.trovaPerEmail(EMAIL))
                .thenReturn(new StoredUser(user, PWD_HASH));

        assertTrue(personalizationService.aggiornaDatiProfilo(user));
    }
    @Test
    void aggiornaDatiProfilo_emailChanged_updatesSessionEmail() {
        loginUser(user);
        Utente updatedUser = new Utente("  Nuova@Email.it ");
        when(personalizationManager.aggiornaDatiProfilo(user, updatedUser))
                .thenReturn(true);
        when(userRepository.trovaPerEmail("  Nuova@Email.it "))
                .thenReturn(new StoredUser(new Utente("nuova@email.it"), PWD_HASH));

        assertTrue(personalizationService.aggiornaDatiProfilo(updatedUser));
        assertEquals("nuova@email.it", UserSession.getEmail(request));
    }
    @Test
    void aggiornaDatiProfilo_failure_keepsSessionEmail() {
        loginUser(user);
        Utente updatedUser = new Utente("email.occupata@email.it");
        when(personalizationManager.aggiornaDatiProfilo(user, updatedUser)).thenReturn(false);

        assertFalse(personalizationService.aggiornaDatiProfilo(updatedUser));
        assertEquals(EMAIL, UserSession.getEmail(request));
        verify(currentSession).setAttribute(anyString(), any());
    }
}
