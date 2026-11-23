
package it.unibo.profile;

import it.unibo.database.DatabaseCore;
import it.unibo.database.DatabaseTransactionRunner;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** Test unitari per RegistrationManager.
 * <p>Verificano i principali criteri di accettazione della registrazione utente.</p>
 */
public class RegistrationManagerTest {
    private UserRepository userRepository;
    private RegistrationManager registrationManager;

    private final String email = "franco@gmail.com";
    private final String password = "Mario77#";
    private final String username = "Franco_";

    /** Crea un repository simulato (mock) e il manager che lo utilizza. */
    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        userRepository = mock(UserRepository.class);
        registrationManager = new RegistrationManager(userRepository, new DatabaseTransactionRunner());
    }

    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    /** Verifica la corretta registrazione di un nuovo utente. */
    @Test
    void registrazioneRiuscita() throws AuthException {
        when(userRepository.save(any(StoredUser.class))).thenReturn(true);

        User profiloSalvato = new User(email);
        profiloSalvato.setUsername(username);

        when(userRepository.findByEmail(email))
                .thenReturn(new StoredUser(profiloSalvato, "hashDiTest"));

        User risultato = registrationManager.register(email, password, username);

        assertNotNull(risultato);
        assertEquals(email, risultato.getEmail());
        assertEquals(username, risultato.getUsername());

        ArgumentCaptor<StoredUser> captor = ArgumentCaptor.forClass(StoredUser.class);
        verify(userRepository).save(captor.capture());

        assertEquals(username, captor.getValue().getProfile().getUsername());
    }

    /** Verifica che una email vuota venga rifiutata, senza toccare il repository. */
    @Test
    void emailVuota() {
        AuthException exception = assertThrows(
                AuthException.class,
                () -> registrationManager.register("", password, username)
        );

        assertEquals(AuthError.INVALID_EMAIL, exception.getError());
        verifyNoInteractions(userRepository);
    }

    /** Verifica che una email con formato non valido venga rifiutata. */
    @Test
    void emailNonValida() {
        AuthException exception = assertThrows(
                AuthException.class,
                () -> registrationManager.register("marioemail.it", password, username)
        );

        assertEquals(AuthError.INVALID_EMAIL, exception.getError());
        verifyNoInteractions(userRepository);
    }

    /** Verifica che uno username non conforme venga rifiutato. */
    @Test
    void usernameNonConforme() {
        AuthException exception = assertThrows(
                AuthException.class,
                () -> registrationManager.register(email, password, "abc")
        );

        assertEquals(AuthError.INVALID_USERNAME, exception.getError());
        verifyNoInteractions(userRepository);
    }

    /** Verifica che una password non conforme venga rifiutata. */
    @Test
    void passwordNonConforme() {
        AuthException exception = assertThrows(
                AuthException.class,
                () -> registrationManager.register(email, "Mario77", username)
        );

        assertEquals(AuthError.INVALID_PASSWORD, exception.getError());
        verifyNoInteractions(userRepository);
    }

    /** Verifica che uno username già utilizzato venga rifiutato. */
    @Test
    void usernameGiaUtilizzato() {
        when(userRepository.usernameExists("franco_")).thenReturn(true);

        AuthException exception = assertThrows(
                AuthException.class,
                () -> registrationManager.register(email, password, "franco_")
        );

        assertEquals(AuthError.USERNAME_ALREADY_USED, exception.getError());
        verify(userRepository, never()).save(any(StoredUser.class));
    }

    /** Verifica che non sia possibile registrare una email già utilizzata. */
    @Test
    void emailGiaUtilizzata() {
        when(userRepository.save(any(StoredUser.class))).thenReturn(false);

        AuthException exception = assertThrows(
                AuthException.class,
                () -> registrationManager.register(email, password, username)
        );

        assertEquals(AuthError.EMAIL_ALREADY_USED, exception.getError());
        verify(userRepository, never()).findByEmail(anyString());
    }

    /**
     * Verifica che la password venga salvata sotto forma di hash
     * e che l'hash corrisponda alla password originale.
     */
    @Test
    void passwordVieneHashataPrimaDelSalvataggio() throws AuthException {
        when(userRepository.save(any(StoredUser.class))).thenReturn(true);
        when(userRepository.findByEmail(email))
                .thenReturn(new StoredUser(new User(email), "hashDiTest"));

        registrationManager.register(email, password, username);

        ArgumentCaptor<StoredUser> captor = ArgumentCaptor.forClass(StoredUser.class);
        verify(userRepository).save(captor.capture());

        String hashSalvato = captor.getValue().getPasswordHash();

        assertNotEquals(password, hashSalvato);
        assertTrue(PasswordHasher.verify(password.toCharArray(), hashSalvato));
    }
}
