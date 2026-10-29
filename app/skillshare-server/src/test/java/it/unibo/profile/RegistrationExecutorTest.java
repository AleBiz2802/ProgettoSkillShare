package it.unibo.profile;

import it.unibo.DatabaseCore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

/**Test unitari per MapDBUserRepository.
 * <p>I test vengono eseguiti usando DatabaseCore in modalità test,
 * quindi il database viene creato in memoria RAM e non modifica
 * il database reale del progetto.</p>
 */
public class RegistrationExecutorTest {
    private static final String COMPLIANT_PWD = "Password123!";
    private static final String COMPLIANT_USERNAME = "Mario123";
    private static final String EMAIL = "mario@email.it";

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
        Utente profilo = new Utente(EMAIL);
        StoredUser utente = new StoredUser(profilo, "hashDiTest");

        boolean risultato = executor.salva(utente);

        assertTrue(risultato);
    }
    /** Verifica che una email già presente venga rifiutata. */
    @Test
    void rifiutaEmailDuplicata() {
        StoredUser primo = new StoredUser(
                new Utente(EMAIL),
                "hash1"
        );
        StoredUser secondo = new StoredUser(
                new Utente(EMAIL),
                "hash2"
        );
        assertTrue(executor.salva(primo));
        assertFalse(executor.salva(secondo));
    }
    /** Verifica la ricerca di un utente tramite email. */
    @Test
    void trovaUtentePerEmail() {
        StoredUser utente = new StoredUser(
                new Utente(EMAIL),
                "hashDiTest"
        );
        executor.salva(utente);
        StoredUser trovato = executor.trovaPerEmail(EMAIL);
        assertNotNull(trovato);
        assertEquals(
                EMAIL,
                trovato.getProfile().getEmail()
        );
    }
    /** Verifica la normalizzazione di maiuscole e spazi nell'email. */
    @Test
    void emailConMaiuscoleSonoConsiderateUguali() {
        StoredUser utente = new StoredUser(
                new Utente(EMAIL.toUpperCase(Locale.ROOT)),
                "hashDiTest"
        );
        assertTrue(executor.salva(utente));
        StoredUser trovato = executor.trovaPerEmail(EMAIL.toLowerCase(Locale.ROOT));
        assertNotNull(trovato);
        assertEquals(
                EMAIL,
                trovato.getProfile().getEmail()
        );
    }
    @Test
    void salvaUtente_usernamePreservato() {
        Utente profile = new Utente(EMAIL);
        profile.setUsername(COMPLIANT_USERNAME);

        StoredUser nuovoUtente = new StoredUser(
            profile,
            PasswordHasher.hash(COMPLIANT_PWD.toCharArray())
        );
        assertTrue(executor.salva(nuovoUtente));
        StoredUser salvato = authRepo.trovaPerEmail(EMAIL);

        assertNotNull(salvato);
        assertEquals(
            COMPLIANT_USERNAME,
            salvato.getProfile().getUsername()
        );
    }
    @Test
    void usernameEsistente_caseInsensitive() {
        String usernameCap = COMPLIANT_USERNAME+"A";
        String usernameLow = COMPLIANT_USERNAME+"a";
        Utente profile = new Utente(EMAIL);
        profile.setUsername(usernameCap);

        StoredUser nuovoUtente = new StoredUser(
            profile,
            PasswordHasher.hash(COMPLIANT_PWD.toCharArray())
        );
        assertTrue(executor.salva(nuovoUtente));

        assertTrue(executor.usernameEsistente(usernameCap));
        assertTrue(executor.usernameEsistente(usernameLow));
        assertTrue(executor.usernameEsistente(usernameCap.toUpperCase(Locale.ROOT)));
        assertTrue(executor.usernameEsistente(usernameCap.toLowerCase(Locale.ROOT)));
    }
    @Test
    void usernameNonEsistente_returnsFalse() {
        assertFalse(
            executor.usernameEsistente("UtenteInesistente")
        );
    }
    @Test
    void registrazione_usernameDuplicato() throws Exception {
        String luigi = "luigi@email.it";
        Utente primoProfilo = new Utente(EMAIL); // Primo utente
        primoProfilo.setUsername(COMPLIANT_USERNAME);

        StoredUser primoUtente = new StoredUser(
            primoProfilo,
            PasswordHasher.hash(COMPLIANT_PWD.toCharArray())
        );
        assertTrue(executor.salva(primoUtente));

        // Secondo utente con username duplicato
        // ma email diversa
        Utente secondoProfilo = new Utente(luigi);
        secondoProfilo.setUsername(COMPLIANT_USERNAME); // Username duplicato

        // Adatta questa chiamata alla firma reale
        // del tuo metodo di registrazione.
        AuthException exception = assertThrows(
            AuthException.class,
            () -> manager.registra(secondoProfilo.getEmail(), COMPLIANT_PWD, secondoProfilo.getUsername())
        );
        assertEquals(
            AuthError.USERNAME_ALREADY_USED,
            exception.getError()
        );
        // La seconda registrazione non deve essere salvata
        assertNull(
            authRepo.trovaPerEmail(luigi)
        );
        assertEquals(   // Il primo account deve rimanere invariato
            COMPLIANT_USERNAME,
            authRepo.trovaPerEmail(EMAIL)
                .getProfile().getUsername()
        );
    }
}