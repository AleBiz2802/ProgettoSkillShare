package it.unibo.profile;

import it.unibo.DatabaseCore;
import it.unibo.skill.Tag;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

public class UserAuthRepositoryTest {
    private UserAuthRepository authRepo;

	private final String email = "alessio@email.it";
	private final String USERNAME = "Alessio";

    private StoredUser user;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        authRepo = new UserAuthRepository();
		RegistrationExecutor regExecutor = new RegistrationExecutor();

        User profile = new User(email);
        profile.setUsername(USERNAME);
		String password = "alessio2802#";
	    user = new StoredUser(profile, PasswordHasher.hash(password.toCharArray()));

        regExecutor.save(user);
    }

    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    @Test
    void trovaUtenteEsistente() {

        StoredUser userFound = authRepo.findByEmail(email);

        assertNotNull(userFound);

        assertEquals(email, userFound.getProfile().getEmail());

        assertEquals(USERNAME, userFound.getProfile().getUsername());

        assertEquals(user.getPasswordHash(), userFound.getPasswordHash());
    }

    @Test
    void emailNormalizzata() {

        assertNotNull(authRepo.findByEmail("  ALESSIO@Email.it  "));
    }

    @Test
    void utenteInesistente() {

        assertNull(authRepo.findByEmail("non.esiste@email.it"));
    }

    @Test
    void emailNullOVuota() {

        assertNull(authRepo.findByEmail(null));

        assertNull(authRepo.findByEmail(""));

        assertNull(authRepo.findByEmail("   "));
    }

    @Test
    void getProfile_unknownOrNullEmail_returnsNull() {

        assertNull(authRepo.getProfile("non.esiste@email.it"));

        assertNull(authRepo.getProfile(null));
    }

    @Test
    void requireProfile_existingUser_returnsProfile() throws AuthException{
        assertEquals(
                USERNAME,
                authRepo.requireProfile("  " + email.toUpperCase(Locale.ROOT) + "  " ).getUsername()
        );
    }
    @Test
    void requireProfile_unknownUser_throwsNotAuthenticated() {
        AuthException thrown = assertThrows(AuthException.class, () -> authRepo.requireProfile("non.esiste@email.it"));

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
    }
    @Test
    void requireProfile_nullOrBlankEmail_throwsNotAuthenticated() {
        AuthException nullEmail = assertThrows(AuthException.class, () -> authRepo.requireProfile(null));
        AuthException blankEmail = assertThrows(AuthException.class, () -> authRepo.requireProfile("   "));

        assertEquals(AuthError.NOT_AUTHENTICATED, nullEmail.getError());
        assertEquals(AuthError.NOT_AUTHENTICATED, blankEmail.getError());
    }

    @Test
    void updateProfile_modificaBio_successo() {

        User result = authRepo.updateProfile(email, "Biografia modificata", List.of());

        assertNotNull(result);

        assertEquals("Biografia modificata", authRepo.getProfile(email).getBio());
    }

    @Test
    void updateProfile_eliminaBio_successo() {

        authRepo.updateProfile(email, "Biografia precedente", List.of());

        User result = authRepo.updateProfile(email, "", List.of());

        assertNotNull(result);

        assertEquals("", authRepo.getProfile(email).getBio());
    }

    @Test
    void updateProfile_sostituisceCompetenze_successo() {

        authRepo.updateProfile(email, "", List.of(new Tag("Java"), new Tag("Python")));

        User result = authRepo.updateProfile(email, "", List.of(new Tag("Java"), new Tag("SQL")));

        assertNotNull(result);

        List<Tag> tags = authRepo.getProfile(email).getTag();

        assertEquals(2, tags.size());

        assertEquals("Java", tags.get(0).getName());

        assertEquals("SQL", tags.get(1).getName());
    }

    @Test
    void updateProfile_eliminaTutteCompetenze_successo() {

        authRepo.updateProfile(email, "", List.of(new Tag("Java")));

        User result = authRepo.updateProfile(email, "", List.of());

        assertNotNull(result);

        assertTrue(authRepo.getProfile(email).getTag().isEmpty());
    }

    @Test
    void updateProfile_utenteInesistente_returnsNull() {

        User result = authRepo.updateProfile("non.esiste@email.it", "Bio", List.of());

        assertNull(result);
    }

    @Test
    void updateProfile_nonModificaEmail() {

        String originalEmail = authRepo.getProfile(email).getEmail();

        authRepo.updateProfile(email, "Nuova bio", List.of());

        assertEquals(originalEmail, authRepo.getProfile(email).getEmail());
    }

    @Test
    void setPhoto_successo() {

        String oldPhoto = authRepo.setPhoto(email, "nuova-foto.jpg");

        assertNull(oldPhoto);

        assertEquals("nuova-foto.jpg", authRepo.getProfile(email).getPhoto());
    }

    @Test
    void setPhoto_restituisceFotoPrecedente() {

        authRepo.setPhoto(email, "vecchia-foto.jpg");

        String oldPhoto = authRepo.setPhoto(email, "nuova-foto.jpg");

        assertEquals("vecchia-foto.jpg", oldPhoto);

        assertEquals("nuova-foto.jpg", authRepo.getProfile(email).getPhoto());
    }

    @Test
    void setPhoto_utenteInesistente_returnsNull() {

        String result = authRepo.setPhoto("non.esiste@email.it", "foto.jpg");

        assertNull(result);
    }

    @Test
    void removePhoto_successo() {

        authRepo.setPhoto(email, "foto.jpg");

        String oldPhoto = authRepo.removePhoto(email);

        assertEquals("foto.jpg", oldPhoto);

        assertNull(authRepo.getProfile(email).getPhoto());
    }

    @Test
    void removePhoto_senzaFoto_returnsNull() {

        String oldPhoto = authRepo.removePhoto(email);

        assertNull(oldPhoto);

        assertNull(authRepo.getProfile(email).getPhoto());
    }

    @Test
    void removePhoto_utenteInesistente_returnsNull() {

        String result = authRepo.removePhoto("non.esiste@email.it");

        assertNull(result);
    }

    @Test
    void usernameEsistente_returnsTrue() {

        User profile = authRepo.findByEmail(email).getProfile();

        profile.setUsername("Alessio");

        assertTrue(authRepo.usernameExists("alessio"));
    }

    @Test
    void usernameNonEsistente_returnsFalse() {

        assertFalse(authRepo.usernameExists("usernameNuovo"));
    }
}