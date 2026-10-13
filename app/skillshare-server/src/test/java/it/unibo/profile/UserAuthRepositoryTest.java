package it.unibo;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class UserAuthRepositoryTest {
    private RegistrationExecutor executor;
    String email ="alessio@email.it";
    String password = "alessio2802#";
    String hashPassword = PasswordHasher.hash(password.toCharArray());
    StoredUser user = new StoredUser(new Utente(email),hashPassword);
    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        executor.salva(user);
    }
    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }
    @Test
    void utenteEsiste(){
        assertTrue(executor.trovaPerEmail(email)!=null);
    }

}
