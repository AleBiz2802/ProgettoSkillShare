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
    private UserAuthRepository authRepo;
    private RegistrationManager manager;

    /** Prepara un nuovo database in memoria prima di ogni test. */
    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        executor = new RegistrationExecutor();
        authRepo = new UserAuthRepository();
        manager = new RegistrationManager(executor);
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


    @Test
    void salvaUtente_usernamePreservato() {

        Utente profile = new Utente("mario@email.it");
        profile.setUsername("Mario123");

        StoredUser nuovoUtente = new StoredUser(
            profile,
            PasswordHasher.hash("password123".toCharArray())
        );

        assertTrue(executor.salva(nuovoUtente));

        StoredUser salvato = authRepo.trovaPerEmail("mario@email.it");

        assertNotNull(salvato);
        assertEquals(
            "Mario123",
            salvato.getProfile().getUsername()
        );
    }


    @Test
    void usernameEsistente_caseInsensitive() {

        Utente profile = new Utente("mario@email.it");
        profile.setUsername("Mario123");

        StoredUser nuovoUtente = new StoredUser(
            profile,
            PasswordHasher.hash("password123".toCharArray())
        );

        assertTrue(executor.salva(nuovoUtente));

        assertTrue(executor.usernameEsistente("Mario123"));
        assertTrue(executor.usernameEsistente("mario123"));
        assertTrue(executor.usernameEsistente("MARIO123"));
        assertTrue(executor.usernameEsistente("  mario123  "));
    }


    @Test
    void usernameNonEsistente_returnsFalse() {

        assertFalse(
            executor.usernameEsistente("UtenteInesistente")
        );
    }


    @Test
    void registrazione_usernameDuplicato() throws Exception {

        // Primo utente
        Utente primoProfilo = new Utente("mario@email.it");
        primoProfilo.setUsername("Mario123");

        StoredUser primoUtente = new StoredUser(
            primoProfilo,
            PasswordHasher.hash("Password123".toCharArray())
        );

        assertTrue(executor.salva(primoUtente));

        // Secondo utente con username duplicato
        // ma email diversa
        Utente secondoProfilo = new Utente("luigi@email.it");
        secondoProfilo.setUsername("mario123");

        // Adatta questa chiamata alla firma reale
        // del tuo metodo di registrazione.
        AuthException exception = assertThrows(
            AuthException.class,
            () -> manager.registra(secondoProfilo.getEmail(), "Password123", secondoProfilo.getUsername())
        );

        assertEquals(
            AuthError.USERNAME_ALREADY_USED,
            exception.getError()
        );

        // La seconda registrazione non deve essere salvata
        assertNull(
            authRepo.trovaPerEmail("luigi@email.it")
        );

        // Il primo account deve rimanere invariato
        assertEquals(
            "Mario123",
            authRepo.trovaPerEmail("mario@email.it")
                .getProfile().getUsername()
        );
    }


}