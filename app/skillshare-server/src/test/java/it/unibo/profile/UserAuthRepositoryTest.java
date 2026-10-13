package it.unibo.profile;

import it.unibo.DatabaseCore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class UserAuthRepositoryTest {
    private UserAuthRepository authExecutor;
    private RegistrationExecutor regExecutor;
    String email ="alessio@email.it";
    String password = "alessio2802#";
    String hashPassword = PasswordHasher.hash(password.toCharArray());
    StoredUser user = new StoredUser(new Utente(email),hashPassword);
    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        regExecutor.salva(user);
    }
    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }
    @Test
    void utenteEsiste(){
        assertTrue(authExecutor.trovaPerEmail(email)!=null);
    }

}
