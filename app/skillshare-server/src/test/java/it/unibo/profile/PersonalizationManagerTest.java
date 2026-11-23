package it.unibo.profile;

import it.unibo.database.DatabaseCore;
import it.unibo.database.DatabaseTransactionRunner;
import it.unibo.adv.AdvRepository;
import it.unibo.adv.Advert;
import it.unibo.skill.Tag;
import it.unibo.skill.TagError;
import it.unibo.skill.TagException;
import it.unibo.skill.TagRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class PersonalizationManagerTest {
    private static final String EMAIL = "prova@email.it";

    private PersonalizationManager personalizationManager;
    private UserRepository userRepository;
    private TagRepository tagRepository;
    private AdvRepository advRepository;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();

        userRepository = mock(UserRepository.class);
        tagRepository = mock(TagRepository.class);
        advRepository = mock(AdvRepository.class);

        personalizationManager = new PersonalizationManager(userRepository, tagRepository, advRepository, new DatabaseTransactionRunner());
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
    void updateProfile_utenteNonEsistente_lanciaAuthException() throws AuthException {

        when(userRepository.requireProfile(EMAIL)).thenThrow(new AuthException(AuthError.NOT_AUTHENTICATED));

        AuthException exception = assertThrows(AuthException.class, () -> personalizationManager.updateProfile(EMAIL, "Bio valida", List.of()));

        assertEquals(AuthError.NOT_AUTHENTICATED, exception.getError());

        verify(userRepository).requireProfile(EMAIL);
        verifyNoInteractions(tagRepository);
    }

    /**
     * Verifica che una biografia lunga esattamente
     * 500 caratteri venga accettata.
     */
    @Test
    void updateProfile_bio500Caratteri_successo() throws Exception {
        User user = new User(EMAIL);
        String bio = "a".repeat(500);

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);

        when(userRepository.updateProfile(EMAIL, bio, List.of())).thenReturn(user);

        User result = personalizationManager.updateProfile(EMAIL, bio, List.of());

        assertSame(user, result);

        verify(userRepository).updateProfile(EMAIL, bio, List.of());
    }

    /**
     * Verifica che una biografia di 501 caratteri
     * venga rifiutata senza modificare il profilo.
     */
    @Test
    void updateProfile_bio501Caratteri_lanciaProfileException() {

        User user = new User(EMAIL);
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
        User user = new User(EMAIL);

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);

        when(userRepository.updateProfile(EMAIL, "", List.of())).thenReturn(user);

        User result = personalizationManager.updateProfile(EMAIL, "", List.of());

        assertSame(user, result);

        verify(userRepository).updateProfile(EMAIL, "", List.of());
    }

    /**
     * Verifica che i nuovi tag vengano salvati
     * e sostituiscano quelli precedenti.
     */
    @Test
    void updateProfile_nuoviTag_successo() throws Exception {
        User user = new User(EMAIL);

        Tag javaInput = new Tag("Java");
        Tag pythonInput = new Tag("Python");

        Tag javaSaved = new Tag("Java");
        Tag pythonSaved = new Tag("Python");

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);

        when(tagRepository.findOrCreate("Java")).thenReturn(javaSaved);
        when(tagRepository.findOrCreate("Python")).thenReturn(pythonSaved);

        when(userRepository.updateProfile(EMAIL, "Bio", List.of(javaSaved, pythonSaved))).thenReturn(user);

        User result = personalizationManager.updateProfile(EMAIL, "Bio", List.of(javaInput, pythonInput));

        assertSame(user, result);

        verify(tagRepository).findOrCreate("Java");
        verify(tagRepository).findOrCreate("Python");

        verify(userRepository).updateProfile(EMAIL, "Bio", List.of(javaSaved, pythonSaved));
    }

    /**
     * Verifica che un tag non valido provochi
     * TagException senza creare tag e senza modificare il profilo.
     */
    @Test
    void updateProfile_tagNonValido_lanciaTagException() throws AuthException{

        User user = new User(EMAIL);

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);

        assertThrows(TagException.class, () -> personalizationManager.updateProfile(EMAIL, "Bio", List.of(new Tag("ab"))));

        verifyNoInteractions(tagRepository);

        verify(userRepository, never()).updateProfile(anyString(), anyString(), anyList());
    }

    /**
     * Verifica che due tag equivalenti vengano rifiutati
     * senza creare tag e senza modificare il profilo.
     */
    @Test
    void updateProfile_tagEquivalenti_lanciaProfileException() throws AuthException{

        User user = new User(EMAIL);

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);

        ProfileException exception = assertThrows(ProfileException.class, () -> personalizationManager.updateProfile(EMAIL, "Bio", List.of(new Tag("Java"), new Tag("JAVA"))));

        assertEquals(ProfileError.DUPLICATE_TAGS, exception.getError());

        verifyNoInteractions(tagRepository);

        verify(userRepository, never()).updateProfile(anyString(), anyString(), anyList());
    }

    @Test
    void updateProfile_repositoryFailure_insertsNoNewTagInCatalog() throws Exception {
        TagRepository catalog = new TagRepository();
        PersonalizationManager manager = new PersonalizationManager(userRepository, catalog, advRepository, new DatabaseTransactionRunner());

        when(userRepository.requireProfile(EMAIL)).thenReturn(new User(EMAIL));
        when(userRepository.updateProfile(eq(EMAIL), anyString(), anyList())).thenThrow(new IllegalStateException("Errore simulato"));

        assertThrows(IllegalStateException.class, () -> manager.updateProfile(EMAIL, "Bio", List.of(new Tag("Chitarra"))));

        assertTrue(catalog.suggest("Chit", List.of()).isEmpty());
    }

    @Test
    void updateProfile_profileNotUpdated_throwsAuthExceptionAndInsertsNoNewTagInCatalog() throws Exception {
        TagRepository catalog = new TagRepository();
        PersonalizationManager manager = new PersonalizationManager(userRepository, catalog, advRepository, new DatabaseTransactionRunner());

        when(userRepository.requireProfile(EMAIL)).thenReturn(new User(EMAIL));
        when(userRepository.updateProfile(eq(EMAIL), anyString(), anyList())).thenReturn(null);

        AuthException exception = assertThrows(AuthException.class, () -> manager.updateProfile(EMAIL, "Bio", List.of(new Tag("Chitarra"))));

        assertEquals(AuthError.NOT_AUTHENTICATED, exception.getError());
        assertTrue(catalog.suggest("Chit", List.of()).isEmpty());
    }

    @Test
    void setPhoto_unknownUser_throwsAuthException() throws Exception {
        when(userRepository.requireProfile(EMAIL)).thenThrow(new AuthException(AuthError.NOT_AUTHENTICATED));

        AuthException exception = assertThrows(AuthException.class,
                () -> personalizationManager.setPhoto(EMAIL, "foto.jpg"));

        assertEquals(AuthError.NOT_AUTHENTICATED, exception.getError());
        verify(userRepository, never()).setPhoto(anyString(), anyString());
    }

    @Test
    void removePhoto_unknownUser_throwsAuthException() throws Exception {
        when(userRepository.requireProfile(EMAIL)).thenThrow(new AuthException(AuthError.NOT_AUTHENTICATED));

        AuthException exception = assertThrows(AuthException.class,
                () -> personalizationManager.removePhoto(EMAIL));

        assertEquals(AuthError.NOT_AUTHENTICATED, exception.getError());
        verify(userRepository, never()).removePhoto(anyString());
    }

    @Test
    void getAdvertsUsingTag_tagUsed_returnsAdvertIds() {

        Tag tag = new Tag("Java");

        Advert adv1 = new Advert();
        adv1.setTitle("adv-1");

        Advert adv2 = new Advert();
        adv2.setTitle("adv-2");

        when(advRepository.getAdvertsUsingTag(tag, "Mario")).thenReturn(List.of(adv1, adv2));

        List<String> result = personalizationManager.getAdvertsUsingTag(tag, "Mario");

        verify(advRepository).getAdvertsUsingTag(tag, "Mario");

        assertEquals(List.of("adv-1", "adv-2"), result);
    }

    @Test
    void getAdvertsUsingTag_tagNotUsed_returnsEmptyList(){

        Tag tag = new Tag("Python");

        when(advRepository.getAdvertsUsingTag(tag, "Mario")).thenReturn(List.of());

        List<String> result = personalizationManager.getAdvertsUsingTag(tag, "Mario");

        assertTrue(result.isEmpty());

        verify(advRepository).getAdvertsUsingTag(tag, "Mario");
    }

    @Test
    void updateProfile_removeUnusedTag_success() throws Exception {
        User user = new User(EMAIL);
        user.setUsername("Mario");
        user.replaceTag(List.of(new Tag("Java"), new Tag("Python")));

        Tag javaSaved = new Tag("Java");

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);
        when(advRepository.getAdvertsUsingTag(any(Tag.class), eq("Mario"))).thenReturn(List.of());
        when(tagRepository.findOrCreate("Java")).thenReturn(javaSaved);
        when(userRepository.updateProfile(EMAIL, "Bio", List.of(javaSaved))).thenReturn(user);

        when(userRepository.updateProfile(eq(EMAIL), eq("Bio aggiornata"), anyList())).thenReturn(user);

		User result = personalizationManager.updateProfile(EMAIL, "Bio aggiornata", List.of(new Tag("Java")));

        assertSame(user, result);

        verify(userRepository).updateProfile(EMAIL, "Bio aggiornata", List.of(javaSaved));

        verify(advRepository).getAdvertsUsingTag(any(Tag.class), eq("Mario"));
    }

    @Test
    void updateProfile_removeUsedTag_throwsTagException() throws Exception {
        User user = new User(EMAIL);
        user.setUsername("Mario");
        user.replaceTag(List.of(new Tag("Java"), new Tag("Python")));

        when(userRepository.getProfile(EMAIL)).thenReturn(user);

        Advert advert = new Advert();
        advert.setTitle("adv-1");

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);
        when(advRepository.getAdvertsUsingTag(any(Tag.class), eq("Mario"))).thenReturn(List.of(advert));

        TagException exception = assertThrows(TagException.class, () -> personalizationManager.updateProfile(EMAIL, "Bio aggiornata", List.of(new Tag("Java"))));

        assertEquals(TagError.USED_IN_ANNOUNCEMENT, exception.getError());
        verify(userRepository, never()).updateProfile(anyString(), anyString(), anyList());
        verifyNoInteractions(tagRepository);
    }

    @Test
    void updateProfile_nullTagsWithUsedTag_throwsTagException() throws AuthException{
        User user = new User(EMAIL);
        user.setUsername("Mario");
        user.replaceTag(List.of(new Tag("Java")));

        when(userRepository.getProfile(EMAIL)).thenReturn(user);

        Advert advert = new Advert();
        advert.setTitle("adv-1");

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);
        when(advRepository.getAdvertsUsingTag(any(Tag.class), eq("Mario"))).thenReturn(List.of(advert));

        TagException exception = assertThrows(TagException.class, () -> personalizationManager.updateProfile(EMAIL, "Bio", null));

        assertEquals(TagError.USED_IN_ANNOUNCEMENT, exception.getError());

        verify(userRepository, never()).updateProfile(anyString(), anyString(), anyList());

        verifyNoInteractions(tagRepository);
    }
}