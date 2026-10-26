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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.util.List;
import it.unibo.skill.Competenza;

class PersonalizationServiceImplTest {
    private static final String EMAIL = "prova@email.it";
    private static final String PWD = "prova123€";

    private PersonalizationManager personalizationManager;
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

    @BeforeEach
    void setUp() throws Exception {
        personalizationManager = mock(PersonalizationManager.class);
        request = mock(HttpServletRequest.class);
        currentSession = null;
        user = new Utente(EMAIL);

        when(request.getSession(false)).thenAnswer(inv -> currentSession);

        personalizationService = new PersonalizationServiceImpl(personalizationManager);
        injectRequest(personalizationService, request);
    }

    /** Verifica che l'operazione non avviene quando utente da aggiornare e' null*/
    @Test
    void aggiornaUtente_nullUser_returnsFalse() {
        boolean result = personalizationService.aggiornaUtente(null);
        assertFalse(result);
        verifyNoInteractions(personalizationManager);
    }

    /** Verifica che l'operazione non avviene quando la sessione e' null*/
    @Test
    void aggiornaUtente_noSession_returnsFalse() {
        boolean result = personalizationService.aggiornaUtente(user);
        assertFalse(result);
        verifyNoInteractions(personalizationManager);
    }

    /** Verifica che l'operazione non avviene quando il user non sta accedendo al sistema*/
    @Test
    void aggiornaUtente_noLoggedUser_returnsFalse() {
        currentSession = newSession();
        boolean result = personalizationService.aggiornaUtente(user);
        assertFalse(result);
    }

    /** Verifica che l'operazione avviene quando il user sta accedendo al sistema e la sessione e' valida*/
    @Test
    void aggiornaUtente_validSession_callsManager() {
        currentSession = newSession();
        currentSession.setAttribute("user", user);
        when(personalizationManager.aggiornaUtente(user, user))
            .thenReturn(true);
        boolean result = personalizationService.aggiornaUtente(user);
        assertTrue(result);   
    }
    /** Verifica che l'operazione non avviene quando la sessione e' null*/
    @Test
    void aggiornaDatiProfilo_noSession_returnsFalse() {
        boolean result = personalizationService.aggiornaDatiProfilo(user);
        assertFalse(result);
        verifyNoInteractions(personalizationManager);
    }
    /** Verifica che l'operazione non avviene quando il user non sta accedendo al sistema*/
    @Test
    void aggiornaDatiProfilo_noLoggedUser_returnsFalse() {
        currentSession = newSession();
        boolean result = personalizationService.aggiornaDatiProfilo(user);
        assertFalse(result);
    }

    /** Verifica che l'operazione avviene quando il user sta accedendo al sistema e la sessione e' valida*/
    @Test
    void aggiornaDatiProfilo_validSession_callsManager() {
        currentSession = newSession();
        currentSession.setAttribute("user", user);
        when(personalizationManager.aggiornaDatiProfilo(user, user))
            .thenReturn(true);
        boolean result = personalizationService.aggiornaDatiProfilo(user);
        assertTrue(result);   
    }

    /**
     * Verifica che, dopo una modifica riuscita, i dati dell'utente vengano aggiornati nella sessione.
     */
    @Test
    void aggiornaDatiProfilo_successo_aggiornaSessione() {

        // Arrange
        currentSession = newSession();

        Utente loggedUser = new Utente(EMAIL);
        loggedUser.setBio("Vecchia biografia");
        loggedUser.setCompetenza(
            new Competenza("Java", "Programmazione")
        );

        currentSession.setAttribute("user", loggedUser);

        Utente updatedUser = new Utente();
        updatedUser.setEmail("nuova@email.it");
        updatedUser.setBio("Nuova biografia");

        updatedUser.replaceCompetenze(List.of(
            new Competenza("Python", "Analisi dati"),
            new Competenza("SQL", "Database")
        ));

        when(personalizationManager.aggiornaDatiProfilo(
            loggedUser, updatedUser
        )).thenReturn(true);

        // Act
        boolean result =
            personalizationService.aggiornaDatiProfilo(updatedUser);

        // Assert
        assertTrue(result);

        Utente sessionUser =
            (Utente) currentSession.getAttribute("user");

        assertNotNull(sessionUser);

        assertEquals("nuova@email.it", sessionUser.getEmail());
        assertEquals("Nuova biografia", sessionUser.getBio());

        assertEquals(2, sessionUser.getCompetenze().size());

        assertEquals(
            "Python",
            sessionUser.getCompetenze().get(0).getNome()
        );

        assertEquals(
            "SQL",
            sessionUser.getCompetenze().get(1).getNome()
        );

        verify(personalizationManager).aggiornaDatiProfilo(
            loggedUser, updatedUser
        );

        verify(currentSession, atLeastOnce()).setAttribute(
            eq("user"), any(Utente.class)
        );
    }
    

    /**
     * Verifica che, se la modifica fallisce,
     * i dati dell'utente nella sessione rimangano invariati.
     */
    @Test
    void aggiornaDatiProfilo_fallimento_nonAggiornaSessione() {

        // Arrange
        currentSession = newSession();

        Utente loggedUser = new Utente(EMAIL);
        loggedUser.setBio("Biografia originale");
        loggedUser.setCompetenza(
            new Competenza("Java", "Programmazione")
        );

        currentSession.setAttribute("user", loggedUser);

        Utente updatedUser = new Utente();
        updatedUser.setEmail("email.occupata@email.it");
        updatedUser.setBio("Biografia modificata");

        updatedUser.replaceCompetenze(List.of(
            new Competenza("Python", "Analisi dati")
        ));

        when(personalizationManager.aggiornaDatiProfilo(
            loggedUser, updatedUser
        )).thenReturn(false);

        // Act
        boolean result =
            personalizationService.aggiornaDatiProfilo(updatedUser);

        // Assert
        assertFalse(result);

        Utente sessionUser =
            (Utente) currentSession.getAttribute("user");

        assertNotNull(sessionUser);

        // I dati originali devono essere preservati
        assertEquals(EMAIL, sessionUser.getEmail());

        assertEquals(
            "Biografia originale",
            sessionUser.getBio()
        );

        assertEquals(1, sessionUser.getCompetenze().size());

        assertEquals(
            "Java",
            sessionUser.getCompetenze().get(0).getNome()
        );

        verify(personalizationManager).aggiornaDatiProfilo(
            loggedUser, updatedUser
        );

        // La sessione non deve essere aggiornata nuovamente
        verify(currentSession, times(1)).setAttribute(
            eq("user"), any(Utente.class)
        );
    }

}