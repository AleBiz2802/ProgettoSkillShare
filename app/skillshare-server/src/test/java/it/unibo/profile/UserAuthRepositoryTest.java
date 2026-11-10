package it.unibo.profile;

import it.unibo.DatabaseCore;
import it.unibo.skill.Tag;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class UserAuthRepositoryTest {

    private UserAuthRepository authRepo;
    private RegistrationExecutor regExecutor;

    private final String email = "alessio@email.it";
    private final String password = "alessio2802#";
    private final String USERNAME = "Alessio";

    private StoredUser user;
    private Utente trovato;

    @BeforeEach
    void setUp() {

        DatabaseCore.enableTestMode();

        authRepo = new UserAuthRepository();
        regExecutor = new RegistrationExecutor();

        Utente profile = new Utente(email);
        profile.setUsername(USERNAME);

        user = new StoredUser(profile, PasswordHasher.hash(password.toCharArray()));

        trovato = user.getProfile();

        regExecutor.salva(user);
    }

    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    @Test
    void trovaUtenteEsistente() {

        StoredUser userFound = authRepo.trovaPerEmail(email);

        assertNotNull(userFound);

        assertEquals(email, userFound.getProfile().getEmail());

        assertEquals(USERNAME, userFound.getProfile().getUsername());

        assertEquals(user.getPasswordHash(), userFound.getPasswordHash());
    }

    @Test
    void emailNormalizzata() {

        assertNotNull(authRepo.trovaPerEmail("  ALESSIO@Email.it  "));
    }

    @Test
    void utenteInesistente() {

        assertNull(authRepo.trovaPerEmail("non.esiste@email.it"));
    }

    @Test
    void emailNullOVuota() {

        assertNull(authRepo.trovaPerEmail(null));

        assertNull(authRepo.trovaPerEmail(""));

        assertNull(authRepo.trovaPerEmail("   "));
    }

    @Test
    void getProfile_unknownOrNullEmail_returnsNull() {

        assertNull(authRepo.getProfile("non.esiste@email.it"));

        assertNull(authRepo.getProfile(null));
    }

    @Test
    void updateProfile_modificaBio_successo() {

        Utente result = authRepo.updateProfile(email, "Biografia modificata", List.of());

        assertNotNull(result);

        assertEquals("Biografia modificata", authRepo.getProfile(email).getBio());
    }

    @Test
    void updateProfile_eliminaBio_successo() {

        authRepo.updateProfile(email, "Biografia precedente", List.of());

        Utente result = authRepo.updateProfile(email, "", List.of());

        assertNotNull(result);

        assertEquals("", authRepo.getProfile(email).getBio());
    }

    @Test
    void updateProfile_sostituisceCompetenze_successo() {

        authRepo.updateProfile(email, "", List.of(new Tag("Java"), new Tag("Python")));

        Utente result = authRepo.updateProfile(email, "", List.of(new Tag("Java"), new Tag("SQL")));

        assertNotNull(result);

        List<Tag> tags = authRepo.getProfile(email).getTag();

        assertEquals(2, tags.size());

        assertEquals("Java", tags.get(0).getName());

        assertEquals("SQL", tags.get(1).getName());
    }

    @Test
    void updateProfile_eliminaTutteCompetenze_successo() {

        authRepo.updateProfile(email, "", List.of(new Tag("Java")));

        Utente result = authRepo.updateProfile(email, "", List.of());

        assertNotNull(result);

        assertTrue(authRepo.getProfile(email).getTag().isEmpty());
    }

    @Test
    void updateProfile_utenteInesistente_returnsNull() {

        Utente result = authRepo.updateProfile("non.esiste@email.it", "Bio", List.of());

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

        assertEquals("nuova-foto.jpg", authRepo.getProfile(email).getFoto());
    }

    @Test
    void setPhoto_restituisceFotoPrecedente() {

        authRepo.setPhoto(email, "vecchia-foto.jpg");

        String oldPhoto = authRepo.setPhoto(email, "nuova-foto.jpg");

        assertEquals("vecchia-foto.jpg", oldPhoto);

        assertEquals("nuova-foto.jpg", authRepo.getProfile(email).getFoto());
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

        assertNull(authRepo.getProfile(email).getFoto());
    }

    @Test
    void removePhoto_senzaFoto_returnsNull() {

        String oldPhoto = authRepo.removePhoto(email);

        assertNull(oldPhoto);

        assertNull(authRepo.getProfile(email).getFoto());
    }

    @Test
    void removePhoto_utenteInesistente_returnsNull() {

        String result = authRepo.removePhoto("non.esiste@email.it");

        assertNull(result);
    }

    @Test
    void usernameEsistente_returnsTrue() {

        Utente profile = authRepo.trovaPerEmail(email).getProfile();

        profile.setUsername("Alessio");

        assertTrue(authRepo.usernameEsistente("alessio"));
    }

    @Test
    void usernameNonEsistente_returnsFalse() {

        assertFalse(authRepo.usernameEsistente("usernameNuovo"));
    }
}