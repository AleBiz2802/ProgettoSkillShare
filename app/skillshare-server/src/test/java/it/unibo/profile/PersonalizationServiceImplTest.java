package it.unibo.profile;

import com.google.gwt.user.server.rpc.jakarta.AbstractRemoteServiceServlet;

import it.unibo.skill.Tag;
import it.unibo.skill.TagException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PersonalizationServiceImplTest {

    private static final String EMAIL = "prova@email.it";

    private PersonalizationManager personalizationManager;
    private PersonalizationServiceImpl personalizationService;

    private HttpServletRequest request;
    private HttpSession currentSession;

    private HttpSession newSession() {
        HttpSession session = mock(HttpSession.class);

        Map<String, Object> sessionAttributes = new HashMap<>();

        doAnswer(answer -> {
            sessionAttributes.put(answer.getArgument(0), answer.getArgument(1));

            return null;
        }).when(session).setAttribute(anyString(), any());

        when(session.getAttribute(anyString())).thenAnswer(answer -> sessionAttributes.get(answer.<String>getArgument(0)));

        doAnswer(answer -> {
            sessionAttributes.clear();

            if (currentSession == session) {
                currentSession = null;
            }

            return null;
        }).when(session).invalidate();

        return session;
    }

    private static void injectRequest(PersonalizationServiceImpl personalizationService, HttpServletRequest request) throws Exception {

        ThreadLocal<HttpServletRequest> perThreadRequest = new ThreadLocal<>();

        perThreadRequest.set(request);

        Field field = AbstractRemoteServiceServlet.class.getDeclaredField("perThreadRequest");

        field.setAccessible(true);
        field.set(personalizationService, perThreadRequest);
    }

    @BeforeEach
    void setUp() throws Exception {

        personalizationManager = mock(PersonalizationManager.class);

        request = mock(HttpServletRequest.class);

        currentSession = null;

        when(request.getSession(false)).thenAnswer(invocation -> currentSession);

        personalizationService = new PersonalizationServiceImpl(personalizationManager);

        injectRequest(personalizationService, request);
    }

    @Test
    void updateProfile_noSession_lanciaAuthException() throws Exception {

        when(personalizationManager.updateProfile(null, "Bio", List.of())).thenThrow(new AuthException(AuthError.NOT_AUTHENTICATED));

        AuthException exception = assertThrows(AuthException.class, () -> personalizationService.updateProfile("Bio", List.of()));

        assertEquals(AuthError.NOT_AUTHENTICATED, exception.getError());

        verify(personalizationManager).updateProfile(null, "Bio", List.of());
    }

    @Test
    void updateProfile_sessionWithoutEmail_lanciaAuthException() throws Exception {

        currentSession = newSession();

        when(personalizationManager.updateProfile(null, "Bio", List.of())).thenThrow(new AuthException(AuthError.NOT_AUTHENTICATED));

        AuthException exception = assertThrows(AuthException.class, () -> personalizationService.updateProfile("Bio", List.of()));

        assertEquals(AuthError.NOT_AUTHENTICATED, exception.getError());

        verify(personalizationManager).updateProfile(null, "Bio", List.of());
    }

    @Test
    void updateProfile_validSession_callsManager() throws Exception {

        currentSession = newSession();

        UserSession.setEmail(currentSession, EMAIL);

        List<Tag> tags = List.of(new Tag("Java"), new Tag("Python"));

        Utente updatedUser = new Utente(EMAIL);

        when(personalizationManager.updateProfile(EMAIL, "Bio", tags)).thenReturn(updatedUser);

        Utente result = personalizationService.updateProfile("Bio", tags);

        assertSame(updatedUser, result);

        verify(personalizationManager).updateProfile(EMAIL, "Bio", tags);
    }

    @Test
    void updateProfile_managerThrowsProfileException_propagatesException() throws Exception {

        currentSession = newSession();

        UserSession.setEmail(currentSession, EMAIL);

        when(personalizationManager.updateProfile(EMAIL, "Bio", List.of())).thenThrow(new ProfileException(ProfileError.BIO_TOO_LONG));

        ProfileException exception = assertThrows(ProfileException.class, () -> personalizationService.updateProfile("Bio", List.of()));

        assertEquals(ProfileError.BIO_TOO_LONG, exception.getError());
    }

    @Test
    void updateProfile_managerThrowsTagException_propagatesException() throws Exception {

        currentSession = newSession();

        UserSession.setEmail(currentSession, EMAIL);

        List<Tag> tags = List.of(new Tag("ab"));

        when(personalizationManager.updateProfile(EMAIL, "Bio", tags)).thenThrow(new TagException(it.unibo.skill.TagError.TOO_SHORT));

        assertThrows(TagException.class, () -> personalizationService.updateProfile("Bio", tags));
    }
}