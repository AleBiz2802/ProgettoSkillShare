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
        User profilo = new User(EMAIL);
        StoredUser utente = new StoredUser(profilo, "hashDiTest");

        boolean risultato = executor.save(utente);

        assertTrue(risultato);
    }
    /** Verifica che una email già presente venga rifiutata. */
    @Test
    void rifiutaEmailDuplicata() {
        StoredUser primo = new StoredUser(
                new User(EMAIL),
                "hash1"
        );
        StoredUser secondo = new StoredUser(
                new User(EMAIL),
                "hash2"
        );
        assertTrue(executor.save(primo));
        assertFalse(executor.save(secondo));
    }
    /** Verifica la ricerca di un utente tramite email. */
    @Test
    void trovaUtentePerEmail() {
        StoredUser utente = new StoredUser(
                new User(EMAIL),
                "hashDiTest"
        );
        executor.save(utente);
        StoredUser trovato = executor.findByEmail(EMAIL);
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
                new User(EMAIL.toUpperCase(Locale.ROOT)),
                "hashDiTest"
        );
        assertTrue(executor.save(utente));
        StoredUser trovato = executor.findByEmail(EMAIL.toLowerCase(Locale.ROOT));
        assertNotNull(trovato);
        assertEquals(
                EMAIL,
                trovato.getProfile().getEmail()
        );
    }
    @Test
    void salvaUtente_usernamePreservato() {
        User profile = new User(EMAIL);
        profile.setUsername(COMPLIANT_USERNAME);

        StoredUser nuovoUtente = new StoredUser(
            profile,
            PasswordHasher.hash(COMPLIANT_PWD.toCharArray())
        );
        assertTrue(executor.save(nuovoUtente));
        StoredUser salvato = authRepo.findByEmail(EMAIL);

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
        User profile = new User(EMAIL);
        profile.setUsername(usernameCap);

        StoredUser nuovoUtente = new StoredUser(
            profile,
            PasswordHasher.hash(COMPLIANT_PWD.toCharArray())
        );
        assertTrue(executor.save(nuovoUtente));

        assertTrue(executor.usernameExists(usernameCap));
        assertTrue(executor.usernameExists(usernameLow));
        assertTrue(executor.usernameExists(usernameCap.toUpperCase(Locale.ROOT)));
        assertTrue(executor.usernameExists(usernameCap.toLowerCase(Locale.ROOT)));
    }
    @Test
    void usernameNonEsistente_returnsFalse() {
        assertFalse(
            executor.usernameExists("UtenteInesistente")
        );
    }
    @Test
    void registrazione_usernameDuplicato(){
        String luigi = "luigi@email.it";
        User primoProfilo = new User(EMAIL); // Primo utente
        primoProfilo.setUsername(COMPLIANT_USERNAME);

        StoredUser primoUtente = new StoredUser(
            primoProfilo,
            PasswordHasher.hash(COMPLIANT_PWD.toCharArray())
        );
        assertTrue(executor.save(primoUtente));

        // Secondo utente con username duplicato
        // ma email diversa
        User secondoProfilo = new User(luigi);
        secondoProfilo.setUsername(COMPLIANT_USERNAME.toLowerCase(Locale.ROOT)); // Username duplicato

        AuthException exception = assertThrows(
            AuthException.class,
            () -> manager.register(secondoProfilo.getEmail(), COMPLIANT_PWD, secondoProfilo.getUsername())
        );
        assertEquals(
            AuthError.USERNAME_ALREADY_USED,
            exception.getError()
        );
        // La seconda registrazione non deve essere salvata
        assertNull(
            authRepo.findByEmail(luigi)
        );
        assertEquals(   // Il primo account deve rimanere invariato
            COMPLIANT_USERNAME,
            authRepo.findByEmail(EMAIL)
                .getProfile().getUsername()
        );
    }
}