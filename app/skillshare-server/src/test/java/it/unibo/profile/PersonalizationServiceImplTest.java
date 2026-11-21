package it.unibo.profile;

import com.google.gwt.user.server.rpc.jakarta.AbstractRemoteServiceServlet;

import it.unibo.adv.AdvRepository;
import it.unibo.skill.Tag;
import it.unibo.skill.TagError;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class PersonalizationServiceImplTest {

    private static final String EMAIL = "prova@email.it";

    private PersonalizationManager personalizationManager;
    private PersonalizationServiceImpl personalizationService;

    private UserAuthRepository userRepository;
    private PhotoStorage photoStorage;
    private AdvRepository advRepository;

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
        userRepository = mock(UserAuthRepository.class);
        photoStorage = mock(PhotoStorage.class);
        advRepository = mock(AdvRepository.class);

        request = mock(HttpServletRequest.class);
        currentSession = null;

        when(request.getSession(false)).thenAnswer(invocation -> currentSession);

        personalizationService = new PersonalizationServiceImpl(personalizationManager, userRepository, photoStorage,advRepository);

        injectRequest(personalizationService, request);
    }

    private void loginUser() {

        currentSession = newSession();

        UserSession.setEmail(currentSession, EMAIL);
    }

    /**
     * Verifica che l'aggiornamento senza sessione
     * restituisca un errore di autenticazione.
     */
    @Test
    void updateProfile_noSession_lanciaAuthException() throws Exception {

        when(personalizationManager.updateProfile(null, "Bio", List.of())).thenThrow(new AuthException(AuthError.NOT_AUTHENTICATED));

        AuthException exception = assertThrows(AuthException.class, () -> personalizationService.updateProfile("Bio", List.of()));

        assertEquals(AuthError.NOT_AUTHENTICATED, exception.getError());

        verify(personalizationManager).updateProfile(null, "Bio", List.of());
    }

    /**
     * Verifica che una sessione senza email
     * restituisca un errore di autenticazione.
     */
    @Test
    void updateProfile_sessionWithoutEmail_lanciaAuthException() throws Exception {

        currentSession = newSession();

        when(personalizationManager.updateProfile(null, "Bio", List.of())).thenThrow(new AuthException(AuthError.NOT_AUTHENTICATED));

        AuthException exception = assertThrows(AuthException.class, () -> personalizationService.updateProfile("Bio", List.of()));

        assertEquals(AuthError.NOT_AUTHENTICATED, exception.getError());

        verify(personalizationManager).updateProfile(null, "Bio", List.of());
    }

    /**
     * Verifica che il servizio utilizzi l'email
     * della sessione e restituisca il profilo aggiornato.
     */
    @Test
    void updateProfile_validSession_callsManager() throws Exception {

        loginUser();

        List<Tag> tags = List.of(new Tag("Java"), new Tag("Python"));

        Utente updatedUser = new Utente(EMAIL);

        when(personalizationManager.updateProfile(EMAIL, "Bio", tags)).thenReturn(updatedUser);

        Utente result = personalizationService.updateProfile("Bio", tags);

        assertSame(updatedUser, result);

        verify(personalizationManager).updateProfile(EMAIL, "Bio", tags);
    }

    /**
     * Verifica che ProfileException venga propagata.
     */
    @Test
    void updateProfile_managerThrowsProfileException_propagatesException() throws Exception {

        loginUser();

        when(personalizationManager.updateProfile(EMAIL, "Bio", List.of())).thenThrow(new ProfileException(ProfileError.BIO_TOO_LONG));

        ProfileException exception = assertThrows(ProfileException.class, () -> personalizationService.updateProfile("Bio", List.of()));

        assertEquals(ProfileError.BIO_TOO_LONG, exception.getError());

        verifyNoInteractions(photoStorage);
    }

    /**
     * Verifica che TagException venga propagata.
     */
    @Test
    void updateProfile_managerThrowsTagException_propagatesException() throws Exception {

        loginUser();

        List<Tag> tags = List.of(new Tag("ab"));

        when(personalizationManager.updateProfile(EMAIL, "Bio", tags)).thenThrow(new TagException(it.unibo.skill.TagError.TOO_SHORT));

        assertThrows(TagException.class, () -> personalizationService.updateProfile("Bio", tags));
    }

    /**
     * Verifica che la rimozione della foto elimini
     * il vecchio file e restituisca il profilo aggiornato.
     */
    @Test
    void removePhoto_validSession_deletesOldPhoto() throws Exception {

        loginUser();

        Utente updatedUser = new Utente(EMAIL);
        updatedUser.setFoto(null);

        when(personalizationManager.removePhoto(EMAIL)).thenReturn("vecchia-foto.jpg");

        when(userRepository.getProfile(EMAIL)).thenReturn(updatedUser);

        Utente result = personalizationService.removePhoto();

        assertSame(updatedUser, result);
        assertNull(result.getFoto());

        verify(personalizationManager).removePhoto(EMAIL);
        verify(photoStorage).delete("vecchia-foto.jpg");
        verify(userRepository).getProfile(EMAIL);
    }

    /**
     * Verifica che senza una foto precedente
     * non venga eliminato alcun file.
     */
    @Test
    void removePhoto_withoutPreviousPhoto_deletesNothing() throws Exception {

        loginUser();

        Utente updatedUser = new Utente(EMAIL);

        when(personalizationManager.removePhoto(EMAIL)).thenReturn(null);

        when(userRepository.getProfile(EMAIL)).thenReturn(updatedUser);

        Utente result = personalizationService.removePhoto();

        assertSame(updatedUser, result);
        assertNull(result.getFoto());

        verifyNoInteractions(photoStorage);
    }

    /**
     * Verifica che un utente non autenticato
     * non possa rimuovere la foto.
     */
    @Test
    void removePhoto_noSession_lanciaAuthException() throws Exception {

        when(personalizationManager.removePhoto(null)).thenThrow(new AuthException(AuthError.NOT_AUTHENTICATED));

        AuthException exception = assertThrows(AuthException.class, () -> personalizationService.removePhoto());

        assertEquals(AuthError.NOT_AUTHENTICATED, exception.getError());

        verify(personalizationManager).removePhoto(null);
        verifyNoInteractions(photoStorage, userRepository);
    }

    /**
     * Verifica che senza email nella sessione
     * venga restituito un errore di autenticazione.
     */
    @Test
    void removePhoto_sessionWithoutEmail_lanciaAuthException() throws Exception {

        currentSession = newSession();

        when(personalizationManager.removePhoto(null)).thenThrow(new AuthException(AuthError.NOT_AUTHENTICATED));

        AuthException exception = assertThrows(AuthException.class, () -> personalizationService.removePhoto());

        assertEquals(AuthError.NOT_AUTHENTICATED, exception.getError());

        verifyNoInteractions(photoStorage, userRepository);
    }

    /**
     * Verifica che, se il manager fallisce,
     * il file precedente non venga eliminato.
     */
    @Test
    void removePhoto_managerFailure_doesNotDeletePhoto() throws Exception {

        loginUser();

        when(personalizationManager.removePhoto(EMAIL)).thenThrow(new AuthException(AuthError.NOT_AUTHENTICATED));

        assertThrows(AuthException.class, () -> personalizationService.removePhoto());

        verifyNoInteractions(photoStorage, userRepository);
    }

    @Test
    void getAdvertsUsingTag_validSession_returnsAdvertIds() throws Exception {
        loginUser();

        Tag tag = new Tag("Java");
        Utente user = new Utente(EMAIL);
        user.setUsername("Mario");

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);
        
        List<String> advertIds = List.of("adv-1", "adv-2");

        when(personalizationManager.getAdvertsUsingTag(tag, "Mario"))
                .thenReturn(advertIds);

        List<String> result = personalizationService.getAdvertsUsingTag(tag);

        assertEquals(advertIds, result);
        verify(personalizationManager).getAdvertsUsingTag(tag, "Mario");
    }

    @Test
    void getAdvertsUsingTag_noAdverts_returnsEmptyList() throws Exception {
        loginUser();
        Utente user = new Utente(EMAIL);
        Tag tag = new Tag("Python");
        user.setUsername("Mario");

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);

        when(personalizationManager.getAdvertsUsingTag(tag, "Mario"))
                .thenReturn(List.of());

        List<String> result = personalizationService.getAdvertsUsingTag(tag);

        assertTrue(result.isEmpty());
        verify(personalizationManager).getAdvertsUsingTag(tag, "Mario");
    }

    @Test
    void getAdvertsUsingTag_noSession_throwsAuthException()
            throws Exception {

        Tag tag = new Tag("Java");

        when(userRepository.requireProfile(null))
            .thenThrow(new AuthException(AuthError.NOT_AUTHENTICATED));

        AuthException exception = assertThrows(
            AuthException.class,
            () -> personalizationService.getAdvertsUsingTag(tag)
        );

        assertEquals(
            AuthError.NOT_AUTHENTICATED,
            exception.getError()
        );

        verify(userRepository).requireProfile(null);
        verifyNoInteractions(personalizationManager);
    }

    @Test
    void updateProfile_tagUsedInAdvert_propagatesTagException()
            throws Exception {

        loginUser();

        List<Tag> updatedTags = List.of(new Tag("Python"));

        when(personalizationManager.updateProfile(EMAIL, "Bio", updatedTags))
                .thenThrow(new TagException(
                        TagError.USED_IN_ANNOUNCEMENT
                ));

        TagException exception = assertThrows(
                TagException.class,
                () -> personalizationService.updateProfile("Bio", updatedTags)
        );

        assertEquals(
                TagError.USED_IN_ANNOUNCEMENT,
                exception.getError()
        );
    }
}
