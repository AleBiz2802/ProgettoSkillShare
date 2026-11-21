package it.unibo.profile;

import it.unibo.adv.AdvRepository;
import it.unibo.adv.Advert;
import it.unibo.skill.Tag;
import it.unibo.skill.TagError;
import it.unibo.skill.TagException;
import it.unibo.skill.TagRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public class PersonalizationManagerTest {

    private static final String EMAIL = "prova@email.it";

    private PersonalizationManager personalizationManager;
    private UserAuthRepository userRepository;
    private TagRepository tagRepository;
    private AdvRepository advRepository;
    

    @BeforeEach
    void setUp() {
        userRepository = mock(UserAuthRepository.class);
        tagRepository = mock(TagRepository.class);
        advRepository = mock(AdvRepository.class);

        personalizationManager = new PersonalizationManager(userRepository, tagRepository,advRepository);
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

        when(userRepository.updateProfile(EMAIL, bio, List.of())).thenReturn(user);

        Utente result = personalizationManager.updateProfile(EMAIL, bio, List.of());

        assertSame(user, result);

        verify(userRepository).updateProfile(EMAIL, bio, List.of());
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

        when(userRepository.updateProfile(EMAIL, "", List.of())).thenReturn(user);

        Utente result = personalizationManager.updateProfile(EMAIL, "", List.of());

        assertSame(user, result);

        verify(userRepository).updateProfile(EMAIL, "", List.of());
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

        when(tagRepository.findOrCreate("Java")).thenReturn(javaSaved);

        when(tagRepository.findOrCreate("Python")).thenReturn(pythonSaved);

        when(userRepository.updateProfile(EMAIL, "Bio", List.of(javaSaved, pythonSaved))).thenReturn(user);

        Utente result = personalizationManager.updateProfile(EMAIL, "Bio", List.of(javaInput, pythonInput));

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

    @Test
    void getAdvertsUsingTag_tagUsed_returnsAdvertIds() throws Exception {

        Utente user = new Utente(EMAIL);
        user.setUsername("Mario");

        Tag tag = new Tag("Java");

        Advert adv1 = new Advert();
        adv1.setId("adv-1");

        Advert adv2 = new Advert();
        adv2.setId("adv-2");

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);

        when(advRepository.getAdvertsUsingTag(tag, "Mario"))
                .thenReturn(List.of(adv1, adv2));

        List<String> result = personalizationManager.getAdvertsUsingTag(tag, EMAIL);
        
        verify(advRepository).getAdvertsUsingTag(tag, "Mario");
        assertEquals(List.of("adv-1", "adv-2"), result);

    }

    @Test
    void getAdvertsUsingTag_tagNotUsed_returnsEmptyList()
            throws Exception {

        Utente user = new Utente(EMAIL);
        user.setUsername("Mario");

        Tag tag = new Tag("Python");

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);

        when(advRepository.getAdvertsUsingTag(tag, "Mario"))
                .thenReturn(List.of());

        List<String> result =
                personalizationManager.getAdvertsUsingTag(tag, EMAIL);

        assertTrue(result.isEmpty());
    }

    @Test
    void updateProfile_removeUnusedTag_success() throws Exception {

        Utente user = new Utente(EMAIL);
        user.setUsername("Mario");
        user.replaceTag(List.of(
            new Tag("Java"),
            new Tag("Python")
        ));

        Tag javaSaved = new Tag("Java");

        when(userRepository.getProfile(EMAIL)).thenReturn(user);
        when(userRepository.requireProfile(EMAIL)).thenReturn(user);

        when(advRepository.getAdvertsUsingTag(any(Tag.class), eq(user.getUsername())))
                .thenReturn(List.of());

        when(tagRepository.findOrCreate("Java")).thenReturn(javaSaved);

        when(userRepository.updateProfile(
                eq(EMAIL),
                eq("Bio aggiornata"),
                anyList()
        )).thenReturn(user);

        Utente result = personalizationManager.updateProfile(
            EMAIL,
            "Bio aggiornata",
            List.of(new Tag("Java"))
        );
        

        assertSame(user, result);

        verify(userRepository).updateProfile(
            EMAIL,
            "Bio aggiornata",
            List.of(javaSaved)
        );

        verify(advRepository).getAdvertsUsingTag(
            any(Tag.class),
            eq("Mario")
        );
    }

    @Test
    void updateProfile_removeUsedTag_throwsTagException() throws Exception {

        Utente user = new Utente(EMAIL);
        user.setUsername("Mario");
        user.replaceTag(List.of(
            new Tag("Java"),
            new Tag("Python")
        ));

        when(userRepository.getProfile(EMAIL)).thenReturn(user);
        when(userRepository.requireProfile(EMAIL)).thenReturn(user);

        Advert advert = new Advert();
        advert.setId("adv-1");

        when(advRepository.getAdvertsUsingTag(
                any(Tag.class),
                eq(user.getUsername())
        )).thenReturn(List.of(advert));

        TagException exception = assertThrows(
            TagException.class,
            () -> personalizationManager.updateProfile(
                EMAIL,
                "Bio aggiornata",
                List.of(new Tag("Java"))
            )
        );

        assertEquals(
            TagError.USED_IN_ANNOUNCEMENT,
            exception.getError()
        );

        verify(userRepository, never()).updateProfile(
            anyString(),
            anyString(),
            anyList()
        );

        verifyNoInteractions(tagRepository);
    }

    @Test
    void updateProfile_nullTags_checksRemovedTags() throws Exception {

        Utente user = new Utente(EMAIL);
        user.setUsername("Mario");
        user.replaceTag(List.of(new Tag("Java")));

        when(userRepository.getProfile(EMAIL)).thenReturn(user);
        when(userRepository.requireProfile(EMAIL)).thenReturn(user);

        Advert advert = new Advert();
        advert.setId("adv-1");

        when(advRepository.getAdvertsUsingTag(
                any(Tag.class),
                eq(user.getUsername())
        )).thenReturn(List.of(advert));

       
        TagException exception = assertThrows(
            TagException.class,
            () -> personalizationManager.updateProfile(
                EMAIL,
                "Bio",
                null
            )
        );

        assertEquals(
            TagError.USED_IN_ANNOUNCEMENT,
            exception.getError()
        );

       
        verify(userRepository, never()).updateProfile(
            anyString(),
            anyString(),
            anyList()
        );
    }

}