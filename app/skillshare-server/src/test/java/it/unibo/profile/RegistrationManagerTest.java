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
    private UserRepository repository;
    private RegistrationManager registrationManager;
    private static final String EMAIL = "mario@email.it";
    private static final String PWD = "Mario77#";
    private static final String PWD_HASH = "hashDiTest";

    /** Prepara un repository simulato prima di ogni test. */
    @BeforeEach
    void setUp() {
        repository = mock(UserRepository.class);
        registrationManager = new RegistrationManager(repository);
    }

    /** Verifica la corretta registrazione di un nuovo utente. */
    @Test
    void registrazioneRiuscita() throws AuthException {
        when(repository.salva(any(StoredUser.class))).thenReturn(true);

        StoredUser utenteSalvato = new StoredUser(new Utente(EMAIL), PWD_HASH);

        when(repository.trovaPerEmail(EMAIL))
                .thenReturn(utenteSalvato);
        Utente risultato = registrationManager.registra(EMAIL, PWD);

        assertNotNull(risultato);
        assertEquals(EMAIL, risultato.getEmail());
    }
    @Test
    void registra_emptyEmail_throwsIllegalArgumentException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> registrationManager.registra("", PWD)
        );
        verify(repository, never()).salva(any(StoredUser.class));
    }
    @Test
    void registra_invalidEmailFormat_throwsIllegalArgumentException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> registrationManager.registra("InvalidMail", PWD)
        );
        verify(repository, never()).salva(any(StoredUser.class));
        // Verifica che salva() non venga invocato mai (data l'emali invalida)
    }
    @Test
    void registra_emailAlreadyUsed_throwsAuthException() {
        when(repository.salva(any(StoredUser.class))).thenReturn(false);

        AuthException ae = assertThrows(
                AuthException.class,
                () -> registrationManager.registra(EMAIL, PWD)
        );
        assertEquals(AuthError.EMAIL_ALREADY_USED, ae.getError());
    }
    @Test
    void registra_nonCompliantPassword_throwsIllegalArgumentException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> registrationManager.registra(EMAIL, "NonCompliant")
        );                                              // Password senza caratteri speciali
        verify(repository, never()).salva(any(StoredUser.class));
    }
    /**
     * Verifica che la password venga salvata sotto forma di hash
     * e che l'hash corrisponda alla password originale.
     */
    @Test
    void passwordVieneHashataPrimaDelSalvataggio() throws AuthException {
        when(repository.salva(any(StoredUser.class))).thenReturn(true);

        StoredUser utenteSalvato =
                new StoredUser(new Utente(EMAIL), PWD_HASH);

        when(repository.trovaPerEmail(EMAIL))
                .thenReturn(utenteSalvato);

        registrationManager.registra(EMAIL, PWD);

        ArgumentCaptor<StoredUser> captor =
                ArgumentCaptor.forClass(StoredUser.class);

        verify(repository).salva(captor.capture());

        StoredUser utentePassatoAlRepository = captor.getValue();

        assertNotEquals(
                PWD,
                utentePassatoAlRepository.getPasswordHash()
        );

        assertTrue(
                PasswordHasher.verify(
                        PWD.toCharArray(),
                        utentePassatoAlRepository.getPasswordHash()
                )
        );
    }
}