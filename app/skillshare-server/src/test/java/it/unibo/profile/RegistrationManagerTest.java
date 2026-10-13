package it.unibo.profile;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Test unitari per RegistrationManager.
 * <p>Verificano i principali criteri di accettazione della registrazione utente.</p>
 */
public class RegistrationManagerTest {

    private RegistrationExecutor repository;
    private RegistrationManager registrationManager;

    /** Prepara un repository simulato prima di ogni test. */
    @BeforeEach
    void setUp() {
        repository = mock(RegistrationExecutor.class);
        registrationManager = new RegistrationManager(repository);
    }

    /** Verifica la corretta registrazione di un nuovo utente. */
    @Test
    void registrazioneRiuscita() throws AuthException {
        String email = "mario@email.it";
        String password = "Mario77#";

        when(repository.salva(any(StoredUser.class))).thenReturn(true);

        StoredUser utenteSalvato =
                new StoredUser(new Utente(email), "hashDiTest");

        when(repository.trovaPerEmail(email))
                .thenReturn(utenteSalvato);

        Utente risultato =
                registrationManager.registra(email, password);

        assertNotNull(risultato);
        assertEquals(email, risultato.getEmail());
    }

    /** Verifica che una email vuota venga rifiutata. */
    @Test
    void emailVuota() {
        assertThrows(
                AuthException.class,
                () -> registrationManager.registra("", "Mario77#")
        );
    }

    /** Verifica che una email con formato non valido venga rifiutata. */
    @Test
    void emailNonValida() {
        assertThrows(
                AuthException.class,
                () -> registrationManager.registra("marioemail.it", "Mario77#")
        );
    }

    /** Verifica che non sia possibile registrare una email già utilizzata. */
    @Test
    void emailGiaUtilizzata() {
        when(repository.salva(any(StoredUser.class)))
                .thenReturn(false);

        assertThrows(
                AuthException.class,
                () -> registrationManager.registra(
                        "mario@email.it",
                        "Mario77#"
                )
        );
    }

    /** Verifica che una password non conforme venga rifiutata. */
    @Test
    void passwordNonConforme() {
        assertThrows(
                AuthException.class,
                () -> registrationManager.registra(
                        "mario@email.it",
                        "Mario77"
                )
        );
    }
    /**
     * Verifica che la password venga salvata sotto forma di hash
     * e che l'hash corrisponda alla password originale.
     */
    @Test
    void passwordVieneHashataPrimaDelSalvataggio() throws AuthException {
        String email = "mario@email.it";
        String password = "Mario77#";

        when(repository.salva(any(StoredUser.class))).thenReturn(true);

        StoredUser utenteSalvato =
                new StoredUser(new Utente(email), "hashDiTest");

        when(repository.trovaPerEmail(email))
                .thenReturn(utenteSalvato);

        registrationManager.registra(email, password);

        ArgumentCaptor<StoredUser> captor =
                ArgumentCaptor.forClass(StoredUser.class);

        verify(repository).salva(captor.capture());

        StoredUser utentePassatoAlRepository = captor.getValue();

        assertNotEquals(
                password,
                utentePassatoAlRepository.getPasswordHash()
        );

        assertTrue(
                PasswordHasher.verify(
                        password.toCharArray(),
                        utentePassatoAlRepository.getPasswordHash()
                )
        );
    }
}