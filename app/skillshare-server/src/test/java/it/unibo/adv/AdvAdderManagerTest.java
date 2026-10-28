package it.unibo.adv;

import it.unibo.DatabaseCore;
import it.unibo.profile.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class AdvAdderManagerTest {
    private static final String MAIL = "alessiobizzarri@email.gb";

    private AdvAdderExecutor executor;
    private AdvAdderManager manager;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        executor = new AdvAdderExecutor();
        manager = new AdvAdderManager(executor);
        registraUtente(MAIL);
    }

    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    /** Inserisce l'utente nel DB di test, altrimenti addOnDb lancia AuthException. */
    private void registraUtente(String mail) {
        new RegistrationExecutor().salva(new StoredUser( new Utente(mail), "pwdHash"));
    }

    @Test
    void aggiuntaValida() throws Exception {
        Advert a = manager.addOnDb("Ripetizioni", "Matematica", "Lun 15-18",
                "Matematica", MAIL, 20f);

        assertEquals("Ripetizioni", a.getTitolo());
        assertEquals("Matematica", a.getCompetenza());
        assertEquals(1, executor.advs().get(MAIL).size());   // verifica la persistenza
    }

    @Test
    void utenteNonRegistrato() {
        assertThrows(AuthException.class, () ->
                manager.addOnDb("T", "D", "O", "C", "sconosciuto@email.it", 10f));
    }

    @Test
    void titoloMancante() {
        assertThrows(IllegalArgumentException.class, () ->
                manager.addOnDb(null, "D", "O", "C", MAIL, 10f));
    }

    @Test
    void titoloVuoto() {
        assertThrows(IllegalArgumentException.class, () ->
                manager.addOnDb("   ", "D", "O", "C", MAIL, 10f));
    }

    @Test
    void descrizioneMancante() {
        assertThrows(IllegalArgumentException.class, () ->
                manager.addOnDb("T", null, "O", "C", MAIL, 10f));
    }

    @Test
    void dispOrariaMancante() {
        assertThrows(IllegalArgumentException.class, () ->
                manager.addOnDb("T", "D", null, "C", MAIL, 10f));
    }

    @Test
    void competenzaMancante() {
        assertThrows(IllegalArgumentException.class, () ->
                manager.addOnDb("T", "D", "O", null, MAIL, 10f));
    }

    @Test
    void prezzoZero() {
        assertThrows(IllegalArgumentException.class, () ->
                manager.addOnDb("T", "D", "O", "C", MAIL, 0f));
    }

    @Test
    void prezzoNegativo() {
        assertThrows(IllegalArgumentException.class, () ->
                manager.addOnDb("T", "D", "O", "C", MAIL, -5f));
    }

    @Test
    void annuncioDuplicato() throws Exception {
        manager.addOnDb("T", "D", "O", "C", MAIL, 10f);

        assertThrows(IllegalArgumentException.class, () ->
                manager.addOnDb("T", "D2", "O2", "C2", MAIL, 99f));
    }

    @Test
    void stessoTitoloUtentiDiversi() throws Exception {
        registraUtente("luca@email.it");
        manager.addOnDb("T", "D", "O", "C", MAIL, 10f);

        assertDoesNotThrow(() ->
                manager.addOnDb("T", "D", "O", "C", "luca@email.it", 10f));
    }
}
