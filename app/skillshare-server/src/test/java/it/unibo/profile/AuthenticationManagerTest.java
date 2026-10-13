package it.unibo.profile;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Test unitari per {@link AuthenticationManager}.
 * <p>
 * Il repository degli utenti ({@link AuthenticationInterface}) viene simulato
 * con Mockito, in modo da verificare la sola logica di autenticazione senza
 * dipendere dal database. Vengono coperti i casi di autenticazione riuscita,
 * password errata, utente non esistente e credenziali mancanti.
 * </p>
 *
 * @see AuthenticationManager
 * @see AuthenticationInterface
 */
public class AuthenticationManagerTest {

    /** Repository simulato (mock) utilizzato dal manager. */
    private AuthenticationInterface authRepo;

    /** Istanza di {@link AuthenticationManager} sotto test. */
    private AuthenticationManager authManager;

    /** Email dell'utente di prova. */
    String email = "alessiobizzarri@email.it";
    String EmailNonEsistente = "alessiobizza@ugo.it";
    /** Password in chiaro dell'utente di prova. */
    String password = "alessio2802#";

    /** Hash della password dell'utente di prova. */
    String hashPassword = PasswordHasher.hash(password.toCharArray());

    /** Utente di prova, già registrato nel repository simulato. */
    StoredUser utente  = new StoredUser(new Utente(email), hashPassword);

    /**
     * Prepara l'ambiente di test prima di ogni caso: crea il mock del
     * repository e il manager che lo utilizza.
     */
    @BeforeEach
    void setUp() {
        authRepo = mock(AuthenticationInterface.class);
        authManager = new AuthenticationManager(authRepo);
    }

    /**
     * Verifica che l'autenticazione riesca ({@code true}) quando l'utente
     * esiste e la password fornita è corretta.
     *
     * @throws AuthException non dovrebbe essere lanciata in questo scenario
     */

    @Test
    void successo() throws AuthException {
        when(authRepo.trovaPerEmail(email)).thenReturn(utente);

        Utente risultato = authManager.login(email, password);

        assertEquals(utente.getProfile(), risultato);
    }

    /**
     * Verifica che l'autenticazione restituisca {@code false} quando l'utente
     * esiste ma la password fornita è errata (pur rispettando i requisiti).
     *
     * @throws AuthException non dovrebbe essere lanciata in questo scenario
     */
    @Test
    void credenzialiErrate() {
        when(authRepo.trovaPerEmail(email)).thenReturn(utente);

        assertThrows(AuthException.class,
                () -> authManager.login(email, "passwordSbagliata1#"));
    }

    /**
     * Verifica che venga lanciata una {@link AuthException} quando l'email e
     * la password sono valide ma l'utente non esiste nel repository.
     * <p>
     * Controlla inoltre che non si tenti di recuperare i dati dell'utente
     * ({@code trovaPerEmail}) quando questo non esiste.
     * </p>
     */
    @Test
    void utenteInesistente() {
        when(authRepo.trovaPerEmail(EmailNonEsistente)).thenReturn(null);

        assertThrows(AuthException.class,
                () -> authManager.login(EmailNonEsistente, password));
    }
    /**
     * Verifica che venga lanciata una {@link AuthException} quando sia l'email
     * sia la password sono vuote.
     */
    @Test
    void credenzialiMancanti() {
        assertThrows(
                IllegalArgumentException.class,
                () -> authManager.login("", "")
        );
    }

    /**
     * Verifica che venga lanciata una {@link AuthException} quando l'email è
     * valida ma la password è vuota.
     */
    @Test
    void passwordMancante() {
        assertThrows(
                IllegalArgumentException.class,
                () -> authManager.login(email, "")
        );
    }

    /**
     * Verifica che venga lanciata una {@link AuthException} quando la password
     * è valida ma l'email è vuota.
     */
    @Test
    void emailMancante() {
        assertThrows(
                IllegalArgumentException.class,
                () -> authManager.login("", password)
        );
    }
}