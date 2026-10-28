package it.unibo.profile;

import it.unibo.DatabaseCore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import it.unibo.skill.Competenza;

import static org.junit.jupiter.api.Assertions.*;

public class UserAuthRepositoryTest {
    private UserAuthRepository authRepo;
    private RegistrationExecutor regExecutor;

    private final String email = "alessio@email.it";
    private final String password = "alessio2802#";
    private StoredUser user;
    private Utente trovato;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        authRepo = new UserAuthRepository();
        regExecutor = new RegistrationExecutor();
        Utente profile = new Utente(email);
        profile.setUsername("Alessio");

        user = new StoredUser(profile, PasswordHasher.hash(password.toCharArray()));
        trovato = user.getProfile();
        regExecutor.salva(user);
    }

    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    @Test
    void trovaUtenteEsistente() {
        StoredUser userFound = authRepo.trovaPerEmail(email);

        assertNotNull(trovato);
        assertEquals(user.getProfile(), trovato);
        assertEquals(user.getPasswordHash(), userFound.getPasswordHash());
    }

    @Test
    void emailNormalizzata() {
        assertNotNull(authRepo.trovaPerEmail("  ALESSIO@Email.it  "));
    }

    @Test
    void utenteInesistente() {
        assertNull(authRepo.trovaPerEmail("non.esiste@email.it"));
    }

    @Test
    void emailNullOVuota() {
        assertNull(authRepo.trovaPerEmail(null));
        assertNull(authRepo.trovaPerEmail(""));
        assertNull(authRepo.trovaPerEmail("   "));
    }

    @Test
    void aggiornaPersonalizzazione_validUser_updatesProfile(){
        Utente updatedUser = new Utente(email);
        updatedUser.setFoto("https://example.com/foto.jpg");
        updatedUser.setBio("Nuova biografia");
        assertTrue(authRepo.aggiornaUtente(email,updatedUser));

        StoredUser storedUser = authRepo.trovaPerEmail(email);
        Utente profile = storedUser.getProfile();

        assertEquals("https://example.com/foto.jpg", profile.getFoto());
        assertEquals("Nuova biografia", profile.getBio());
    }

    @Test
    void aggiornaPersonalizzazione_unknownEmail_returnsFalse(){
        assertFalse(authRepo.aggiornaUtente("non.esiste@email.it",trovato));
        
    }

    @Test
    void aggiornaPersonalizzazione_nullUser_returnsFalse(){
        assertFalse(authRepo.aggiornaUtente(email,null));
        
    }

    @Test
    void aggiornaDatiProfilo_modificaEmail_successo() {

        String nuovaEmail = "alessio.nuovo@email.it";

        Utente updatedUser = new Utente();
        updatedUser.setEmail(nuovaEmail);

        boolean result = authRepo.aggiornaDatiProfilo(
            email, updatedUser
        );

        assertTrue(result);

        // La vecchia email non deve più esistere
        assertNull(authRepo.trovaPerEmail(email));

        // La nuova email deve esistere
        StoredUser updatedStoredUser =
            authRepo.trovaPerEmail(nuovaEmail);

        assertNotNull(updatedStoredUser);

        assertEquals(
            nuovaEmail,
            updatedStoredUser.getProfile().getEmail()
        );

        // La password deve rimanere invariata
        assertEquals(
            user.getPasswordHash(),
            updatedStoredUser.getPasswordHash()
        );
    }


    @Test
    void aggiornaDatiProfilo_modificaBio_successo() {

        Utente updatedUser = new Utente();
        updatedUser.setEmail(email);
        updatedUser.setBio("Biografia modificata");

        boolean result = authRepo.aggiornaDatiProfilo(
            email, updatedUser
        );

        assertTrue(result);

        StoredUser storedUser = authRepo.trovaPerEmail(email);

        assertEquals(
            "Biografia modificata",
            storedUser.getProfile().getBio()
        );
    }

    @Test
    void aggiornaDatiProfilo_eliminaBio_successo() {

        // Biografia iniziale
        trovato.setBio("Biografia precedente");

        Utente updatedUser = new Utente();
        updatedUser.setEmail(email);
        updatedUser.setBio("");

        boolean result = authRepo.aggiornaDatiProfilo(
            email, updatedUser
        );

        assertTrue(result);

        assertEquals(
            "",
            authRepo.trovaPerEmail(email)
                .getProfile().getBio()
        );
    }

    @Test
    void aggiornaDatiProfilo_modificaCompetenze_successo() {

        trovato.setCompetenza(
            new Competenza("Java", "Programmazione")
        );

        trovato.setCompetenza(
            new Competenza("Python", "Analisi dati")
        );

        Utente updatedUser = new Utente();
        updatedUser.setEmail(email);

        updatedUser.replaceCompetenze(List.of(
            new Competenza("Java", "Backend"),
            new Competenza("SQL", "Database")
        ));

        boolean result = authRepo.aggiornaDatiProfilo(
            email, updatedUser
        );

        assertTrue(result);

        List<Competenza> resultCompetenze =
            authRepo.trovaPerEmail(email)
                .getProfile().getCompetenze();

        assertEquals(2, resultCompetenze.size());

        assertEquals("Java", resultCompetenze.get(0).getNome());
        assertEquals("Backend", resultCompetenze.get(0).getDescrizione());

        assertEquals("SQL", resultCompetenze.get(1).getNome());
    }

    @Test
    void aggiornaDatiProfilo_eliminaTutteCompetenze_successo() {

        trovato.setCompetenza(
            new Competenza("Java", "Programmazione")
        );

        Utente updatedUser = new Utente();
        updatedUser.setEmail(email);

        updatedUser.replaceCompetenze(List.of());

        boolean result = authRepo.aggiornaDatiProfilo(
            email, updatedUser
        );

        assertTrue(result);

        assertTrue(
            authRepo.trovaPerEmail(email)
                .getProfile().getCompetenze().isEmpty()
        );
    }

    @Test
    void aggiornaDatiProfilo_emailDuplicata_fallisce() {

        String secondaEmail = "maria@email.it";

        StoredUser secondoUtente = new StoredUser(
            new Utente(secondaEmail),
            PasswordHasher.hash("maria123#".toCharArray())
        );

        regExecutor.salva(secondoUtente);

        Utente updatedUser = new Utente();
        updatedUser.setEmail(secondaEmail);

        boolean result = authRepo.aggiornaDatiProfilo(
            email, updatedUser
        );

        assertFalse(result);

        // Entrambi gli utenti devono rimanere presenti
        assertNotNull(authRepo.trovaPerEmail(email));
        assertNotNull(authRepo.trovaPerEmail(secondaEmail));

        // L'email originale non deve essere cambiata
        assertEquals(
            email,
            authRepo.trovaPerEmail(email)
                .getProfile().getEmail()
        );
    }
    @Test
    void aggiornaDatiProfilo_emailNonValida_fallisce() {

        Utente updatedUser = new Utente();
        updatedUser.setEmail("email-non-valida");

        boolean result = authRepo.aggiornaDatiProfilo(
            email, updatedUser
        );

        assertFalse(result);

        assertNotNull(authRepo.trovaPerEmail(email));
    }


    @Test
    void usernameEsistente_returnsTrue() {

        // Utente già registrato nel setUp()
        Utente profile = authRepo.trovaPerEmail(email).getProfile();

        profile.setUsername("Alessio");

        assertTrue(
            authRepo.usernameEsistente("alessio")
        );
    }

    @Test
    void usernameNonEsistente_returnsFalse() {

        assertFalse(
            authRepo.usernameEsistente("usernameNuovo")
        );
    }



}