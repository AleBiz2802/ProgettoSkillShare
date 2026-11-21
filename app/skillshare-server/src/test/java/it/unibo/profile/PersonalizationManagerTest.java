package it.unibo.profile;

import it.unibo.skill.Tag;
import it.unibo.skill.TagException;
import it.unibo.skill.TagRepository;
import it.unibo.DatabaseCore;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class PersonalizationManagerTest {

    private static final String EMAIL = "prova@email.it";

    private PersonalizationManager personalizationManager;
    private UserAuthRepository userRepository;
    private TagRepository tagRepository;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();

        userRepository = mock(UserAuthRepository.class);
        tagRepository = mock(TagRepository.class);

        personalizationManager = new PersonalizationManager(userRepository, tagRepository);
    }

    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    /**
     * Verifica che un utente inesistente provochi
     * un errore di autenticazione.
     */
    @Test
    void updateProfile_utenteNonEsistente_lanciaAuthException() {

        when(userRepository.getProfile(EMAIL)).thenReturn(null);

        AuthException exception = assertThrows(AuthException.class, () -> personalizationManager.updateProfile(EMAIL, "Bio valida", List.of()));

        assertEquals(AuthError.NOT_AUTHENTICATED, exception.getError());

        verify(userRepository).getProfile(EMAIL);
        verifyNoInteractions(tagRepository);
    }

    /**
     * Verifica che una biografia lunga esattamente
     * 500 caratteri venga accettata.
     */
    @Test
    void updateProfile_bio500Caratteri_successo() throws Exception {
        Utente user = new Utente(EMAIL);
        String bio = "a".repeat(500);

        when(userRepository.getProfile(EMAIL)).thenReturn(user);

        when(userRepository.updateProfileWithoutCommit(EMAIL, bio, List.of())).thenReturn(user);

        Utente result = personalizationManager.updateProfile(EMAIL, bio, List.of());

        assertSame(user, result);

        verify(userRepository).updateProfileWithoutCommit(EMAIL, bio, List.of());
    }

    /**
     * Verifica che una biografia di 501 caratteri
     * venga rifiutata senza modificare il profilo.
     */
    @Test
    void updateProfile_bio501Caratteri_lanciaProfileException() {

        Utente user = new Utente(EMAIL);
        String bio = "a".repeat(501);

        when(userRepository.getProfile(EMAIL)).thenReturn(user);

        ProfileException exception = assertThrows(ProfileException.class, () -> personalizationManager.updateProfile(EMAIL, bio, List.of()));

        assertEquals(ProfileError.BIO_TOO_LONG, exception.getError());

        verify(userRepository, never()).updateProfile(anyString(), anyString(), anyList());

        verifyNoInteractions(tagRepository);
    }

    /**
     * Verifica che una biografia vuota venga accettata.
     */
    @Test
    void updateProfile_bioVuota_successo() throws Exception {
        Utente user = new Utente(EMAIL);

        when(userRepository.getProfile(EMAIL)).thenReturn(user);

        when(userRepository.updateProfileWithoutCommit(EMAIL, "", List.of())).thenReturn(user);

        Utente result = personalizationManager.updateProfile(EMAIL, "", List.of());

        assertSame(user, result);

        verify(userRepository).updateProfileWithoutCommit(EMAIL, "", List.of());
    }

    /**
     * Verifica che i nuovi tag vengano salvati
     * e sostituiscano quelli precedenti.
     */
    @Test
    void updateProfile_nuoviTag_successo() throws Exception {
        Utente user = new Utente(EMAIL);

        Tag javaInput = new Tag("Java");
        Tag pythonInput = new Tag("Python");

        Tag javaSaved = new Tag("Java");
        Tag pythonSaved = new Tag("Python");

        when(userRepository.getProfile(EMAIL)).thenReturn(user);

        when(tagRepository.findOrCreateWithoutCommit("Java")).thenReturn(javaSaved);
        when(tagRepository.findOrCreateWithoutCommit("Python")).thenReturn(pythonSaved);

        when(userRepository.updateProfileWithoutCommit(EMAIL, "Bio", List.of(javaSaved, pythonSaved))).thenReturn(user);

        Utente result = personalizationManager.updateProfile(EMAIL, "Bio", List.of(javaInput, pythonInput));

        assertSame(user, result);

        verify(tagRepository).findOrCreateWithoutCommit("Java");
        verify(tagRepository).findOrCreateWithoutCommit("Python");

        verify(userRepository).updateProfileWithoutCommit(EMAIL, "Bio", List.of(javaSaved, pythonSaved));
    }

    /**
     * Verifica che un tag non valido provochi
     * TagException senza creare tag e senza modificare il profilo.
     */
    @Test
    void updateProfile_tagNonValido_lanciaTagException() {

        Utente user = new Utente(EMAIL);

        when(userRepository.getProfile(EMAIL)).thenReturn(user);

        assertThrows(TagException.class, () -> personalizationManager.updateProfile(EMAIL, "Bio", List.of(new Tag("ab"))));

        verifyNoInteractions(tagRepository);

        verify(userRepository, never()).updateProfile(anyString(), anyString(), anyList());
    }

    /**
     * Verifica che due tag equivalenti vengano rifiutati
     * senza creare tag e senza modificare il profilo.
     */
    @Test
    void updateProfile_tagEquivalenti_lanciaProfileException() {

        Utente user = new Utente(EMAIL);

        when(userRepository.getProfile(EMAIL)).thenReturn(user);

        ProfileException exception = assertThrows(ProfileException.class, () -> personalizationManager.updateProfile(EMAIL, "Bio", List.of(new Tag("Java"), new Tag("JAVA"))));

        assertEquals(ProfileError.DUPLICATE_TAGS, exception.getError());

        verifyNoInteractions(tagRepository);

        verify(userRepository, never()).updateProfile(anyString(), anyString(), anyList());
    }
}