package it.unibo;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestTemplate;

import static org.junit.jupiter.api.Assertions.*;

public class MapDBUserAuthRepositoryTest {
    private AuthenticationInterface authRepo;
    String email ="alessio@email.it";
    String password = "alessio2802#";
    String hashPassword = PasswordHasher.hash(password.toCharArray());
    StoredUser alessio = new StoredUser(new Utente(email),hashPassword);
    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        authRepo = new MapDBUserAuthRepository();
        authRepo.salva(alessio);
    }
    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }
    @Test
    void utenteEsiste(){
        assertTrue(authRepo.checkIfExists(email));
    }

}
