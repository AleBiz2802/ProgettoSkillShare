package it.unibo.profile;

import it.unibo.DatabaseCore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class UserAuthRepositoryTest {
    private UserAuthRepository authRepo;
    private RegistrationExecutor regExecutor;

    private final String email = "alessio@email.it";
    private final String password = "alessio2802#";
    private StoredUser user;
    private Utente trovato;
    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        authRepo = new UserAuthRepository();
        regExecutor = new RegistrationExecutor();
        user = new StoredUser(new Utente(email),
                PasswordHasher.hash(password.toCharArray()));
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

        assertNotNull(trovato);
        assertEquals(user.getProfile(), trovato);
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
}