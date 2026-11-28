package it.unibo.profile;

import it.unibo.database.DatabaseCore;
import it.unibo.database.DatabaseTransactionRunner;
import it.unibo.skill.Tag;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

public class UserRepositoryTest{
    private UserRepository repository;

	private final String email = "alessio@email.it";
	private final String USERNAME = "Alessio";

    private static final String COMPLIANT_PWD = "Password123!";
    private static final String COMPLIANT_USERNAME = "Mario123";
    private static final String OTHER_EMAIL = "mario@email.it";

    private StoredUser user;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        repository = new UserRepository();

        User profile = new User(email);
        profile.setUsername(USERNAME);
		String password = "alessio2802#";
	    user = new StoredUser(profile, PasswordHasher.hash(password.toCharArray()));

        repository.save(user);
    }

    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    @Test
    void trovaUtenteEsistente() {

        StoredUser userFound = repository.findByEmail(email);

        assertNotNull(userFound);

        assertEquals(email, userFound.getProfile().getEmail());

        assertEquals(USERNAME, userFound.getProfile().getUsername());

        assertEquals(user.getPasswordHash(), userFound.getPasswordHash());
    }

    @Test
    void emailNormalizzata() {

        assertNotNull(repository.findByEmail("  ALESSIO@Email.it  "));
    }

    @Test
    void utenteInesistente() {

        assertNull(repository.findByEmail("non.esiste@email.it"));
    }

    @Test
    void emailNullOVuota() {

        assertNull(repository.findByEmail(null));

        assertNull(repository.findByEmail(""));

        assertNull(repository.findByEmail("   "));
    }

    @Test
    void getProfile_unknownOrNullEmail_returnsNull() {

        assertNull(repository.getProfile("non.esiste@email.it"));

        assertNull(repository.getProfile(null));
    }

    @Test
    void requireProfile_existingUser_returnsProfile() throws AuthException{
        assertEquals(
                USERNAME,
                repository.requireProfile("  " + email.toUpperCase(Locale.ROOT) + "  " ).getUsername()
        );
    }
    @Test
    void requireProfile_unknownUser_throwsNotAuthenticated() {
        AuthException thrown = assertThrows(AuthException.class, () -> repository.requireProfile("non.esiste@email.it"));

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
    }
    @Test
    void requireProfile_nullOrBlankEmail_throwsNotAuthenticated() {
        AuthException nullEmail = assertThrows(AuthException.class, () -> repository.requireProfile(null));
        AuthException blankEmail = assertThrows(AuthException.class, () -> repository.requireProfile("   "));

        assertEquals(AuthError.NOT_AUTHENTICATED, nullEmail.getError());
        assertEquals(AuthError.NOT_AUTHENTICATED, blankEmail.getError());
    }

    @Test
    void updateProfile_modificaBio_successo() {

        User result = repository.updateProfile(email, "Biografia modificata", List.of());

        assertNotNull(result);

        assertEquals("Biografia modificata", repository.getProfile(email).getBio());
    }

    @Test
    void updateProfile_eliminaBio_successo() {

        repository.updateProfile(email, "Biografia precedente", List.of());

        User result = repository.updateProfile(email, "", List.of());

        assertNotNull(result);

        assertEquals("", repository.getProfile(email).getBio());
    }

    @Test
    void updateProfile_sostituisceCompetenze_successo() {

        repository.updateProfile(email, "", List.of(new Tag("Java"), new Tag("Python")));

        User result = repository.updateProfile(email, "", List.of(new Tag("Java"), new Tag("SQL")));

        assertNotNull(result);

        List<Tag> tags = repository.getProfile(email).getTag();

        assertEquals(2, tags.size());

        assertEquals("Java", tags.get(0).getName());

        assertEquals("SQL", tags.get(1).getName());
    }

    @Test
    void updateProfile_eliminaTutteCompetenze_successo() {

        repository.updateProfile(email, "", List.of(new Tag("Java")));

        User result = repository.updateProfile(email, "", List.of());

        assertNotNull(result);

        assertTrue(repository.getProfile(email).getTag().isEmpty());
    }

    @Test
    void updateProfile_utenteInesistente_returnsNull() {

        User result = repository.updateProfile("non.esiste@email.it", "Bio", List.of());

        assertNull(result);
    }

    @Test
    void updateProfile_nonModificaEmail() {

        String originalEmail = repository.getProfile(email).getEmail();

        repository.updateProfile(email, "Nuova bio", List.of());

        assertEquals(originalEmail, repository.getProfile(email).getEmail());
    }

    @Test
    void setPhoto_successo() {

        String oldPhoto = repository.setPhoto(email, "nuova-foto.jpg");

        assertNull(oldPhoto);

        assertEquals("nuova-foto.jpg", repository.getProfile(email).getPhoto());
    }

    @Test
    void setPhoto_restituisceFotoPrecedente() {

        repository.setPhoto(email, "vecchia-foto.jpg");

        String oldPhoto = repository.setPhoto(email, "nuova-foto.jpg");

        assertEquals("vecchia-foto.jpg", oldPhoto);

        assertEquals("nuova-foto.jpg", repository.getProfile(email).getPhoto());
    }

    @Test
    void setPhoto_utenteInesistente_returnsNull() {

        String result = repository.setPhoto("non.esiste@email.it", "foto.jpg");

        assertNull(result);
    }

    @Test
    void removePhoto_successo() {

        repository.setPhoto(email, "foto.jpg");

        String oldPhoto = repository.removePhoto(email);

        assertEquals("foto.jpg", oldPhoto);

        assertNull(repository.getProfile(email).getPhoto());
    }

    @Test
    void removePhoto_senzaFoto_returnsNull() {

        String oldPhoto = repository.removePhoto(email);

        assertNull(oldPhoto);

        assertNull(repository.getProfile(email).getPhoto());
    }

    @Test
    void removePhoto_utenteInesistente_returnsNull() {

        String result = repository.removePhoto("non.esiste@email.it");

        assertNull(result);
    }

    @Test
    void usernameEsistente_returnsTrue() {

        User profile = repository.findByEmail(email).getProfile();

        profile.setUsername("Alessio");

        assertTrue(repository.usernameExists("alessio"));
    }

    @Test
    void usernameNonEsistente_returnsFalse() {

        assertFalse(repository.usernameExists("usernameNuovo"));
    }

    @Test
    void usernameEsistente_caseInsensitive() {
        String usernameCap = COMPLIANT_USERNAME + "A";
        String usernameLow = COMPLIANT_USERNAME + "a";
        User profile = new User(OTHER_EMAIL);
        profile.setUsername(usernameCap);

        assertTrue(repository.save(new StoredUser(profile, PasswordHasher.hash(COMPLIANT_PWD.toCharArray()))));

        assertTrue(repository.usernameExists(usernameCap));
        assertTrue(repository.usernameExists(usernameLow));
        assertTrue(repository.usernameExists(usernameCap.toUpperCase(Locale.ROOT)));
        assertTrue(repository.usernameExists(usernameCap.toLowerCase(Locale.ROOT)));
    }

    @Test
    void findByUsername_existingUser_returnsProfile() {
        User found = repository.findByUsername(USERNAME);

        assertNotNull(found);
        assertEquals(email, found.getEmail());
    }
    @Test
    void findByUsername_differentCase_returnsProfile() {
        User found = repository.findByUsername("  " + USERNAME.toUpperCase(Locale.ROOT) + "  ");

        assertNotNull(found);
        assertEquals(email, found.getEmail());
    }
    @Test
    void findByUsername_unknownUsername_returnsNull() {
        assertNull(repository.findByUsername("usernameNuovo"));
    }
    @Test
    void findByUsername_emailAsUsername_returnsNull() {
        assertNull(repository.findByUsername(email));
    }
    @Test
    void findByUsername_nullUsername_returnsNull() {
        assertNull(repository.findByUsername(null));
    }
    @Test
    void salvaUtente() {
        assertTrue(repository.save(new StoredUser(new User(OTHER_EMAIL), "hashDiTest")));
    }

    @Test
    void rifiutaEmailDuplicata() {
        assertTrue(repository.save(new StoredUser(new User(OTHER_EMAIL), "hash1")));
        assertFalse(repository.save(new StoredUser(new User(OTHER_EMAIL), "hash2")));
    }

    @Test
    void emailConMaiuscoleSonoConsiderateUguali() {
        StoredUser utente = new StoredUser(new User(OTHER_EMAIL.toUpperCase(Locale.ROOT)), "hashDiTest");

        assertTrue(repository.save(utente));

        StoredUser trovato = repository.findByEmail(OTHER_EMAIL.toLowerCase(Locale.ROOT));
        assertNotNull(trovato);
        assertEquals(OTHER_EMAIL, trovato.getProfile().getEmail());
    }

    @Test
    void salvaUtente_usernamePreservato() {
        User profile = new User(OTHER_EMAIL);
        profile.setUsername(COMPLIANT_USERNAME);

        assertTrue(repository.save(new StoredUser(profile, PasswordHasher.hash(COMPLIANT_PWD.toCharArray()))));

        StoredUser salvato = repository.findByEmail(OTHER_EMAIL);
        assertNotNull(salvato);
        assertEquals(COMPLIANT_USERNAME, salvato.getProfile().getUsername());
    }

    @Test
    void registrazione_usernameDuplicato() {
        String luigi = "luigi@email.it";
        User primoProfilo = new User(OTHER_EMAIL);
        primoProfilo.setUsername(COMPLIANT_USERNAME);
        assertTrue(repository.save(new StoredUser(primoProfilo, PasswordHasher.hash(COMPLIANT_PWD.toCharArray()))));
        DatabaseCore.commit();  // Il rollback del manager non deve annullare gli utenti già presenti

        RegistrationManager manager = new RegistrationManager(repository, new DatabaseTransactionRunner());
        AuthException exception = assertThrows(
                AuthException.class,
                () -> manager.register(luigi, COMPLIANT_PWD, COMPLIANT_USERNAME.toLowerCase(Locale.ROOT))
        );

        assertEquals(AuthError.USERNAME_ALREADY_USED, exception.getError());
        assertNull(repository.findByEmail(luigi));
        assertEquals(COMPLIANT_USERNAME, repository.findByEmail(OTHER_EMAIL).getProfile().getUsername());
    }

    @Test
    void updateFirstAccess_unknownOrNullEmail_throwsNotAuthenticated() {
        AuthException unknown = assertThrows(AuthException.class,
                () -> repository.updateFirstAccess("non.esiste@email.it", false));
        AuthException nullEmail = assertThrows(AuthException.class,
                () -> repository.updateFirstAccess(null, false));

        assertEquals(AuthError.NOT_AUTHENTICATED, unknown.getError());
        assertEquals(AuthError.NOT_AUTHENTICATED, nullEmail.getError());
    }
}