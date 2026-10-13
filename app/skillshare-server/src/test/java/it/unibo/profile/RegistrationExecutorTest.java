package it.unibo.profile;

import it.unibo.DatabaseCore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**Test unitari per MapDBUserRepository.
 * <p>I test vengono eseguiti usando DatabaseCore in modalità test,
 * quindi il database viene creato in memoria RAM e non modifica
 * il database reale del progetto.</p>
 */
public class RegistrationExecutorTest {

    private RegistrationExecutor executor;

    /** Prepara un nuovo database in memoria prima di ogni test. */
    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        executor = new RegistrationExecutor();
    }

    /** Chiude il database di test dopo ogni test. */
    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    /** Verifica il corretto salvataggio di un nuovo utente. */
    @Test
    void salvaUtente() {
        Utente profilo = new Utente("mario@email.it");
        StoredUser utente = new StoredUser(profilo, "hashDiTest");

        boolean risultato = executor.salva(utente);

        assertTrue(risultato);
    }

    /** Verifica che una email già presente venga rifiutata. */
    @Test
    void rifiutaEmailDuplicata() {
        StoredUser primo = new StoredUser(
                new Utente("mario@email.it"),
                "hash1"
        );

        StoredUser secondo = new StoredUser(
                new Utente("mario@email.it"),
                "hash2"
        );

        assertTrue(executor.salva(primo));
        assertFalse(executor.salva(secondo));
    }

    /** Verifica la ricerca di un utente tramite email. */
    @Test
    void trovaUtentePerEmail() {
        StoredUser utente = new StoredUser(
                new Utente("mario@email.it"),
                "hashDiTest"
        );

        executor.salva(utente);

        StoredUser trovato = executor.trovaPerEmail("mario@email.it");

        assertNotNull(trovato);
        assertEquals(
                "mario@email.it",
                trovato.getProfile().getEmail()
        );
    }

    /** Verifica la normalizzazione di maiuscole e spazi nell'email. */
    @Test
    void emailConMaiuscoleSonoConsiderateUguali() {
        StoredUser utente = new StoredUser(
                new Utente(" Mario@Email.IT "),
                "hashDiTest"
        );

        assertTrue(executor.salva(utente));

        StoredUser trovato = executor.trovaPerEmail("mario@email.it");

        assertNotNull(trovato);
        assertEquals(
                "mario@email.it",
                trovato.getProfile().getEmail()
        );
    }
}