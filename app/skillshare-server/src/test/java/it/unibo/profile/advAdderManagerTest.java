package it.unibo.profile;

import it.unibo.DatabaseCore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class advAdderManagerTest {
    private static final String MAIL = "alessiobizzarri@email.gb";

    private advAdderExecutor executor;
    private advAdderManager manager;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        executor = new advAdderExecutor();
        manager = new advAdderManager(executor);
        registraUtente(MAIL);
    }

    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    /** Inserisce l'utente nel DB di test, altrimenti addOnDb lancia AuthException. */
    private void registraUtente(String mail) {
        new UserAuthRepository().users().put(mail, new StoredUser());
    }

    @Test
    void aggiuntaValida() throws Exception {
        Annuncio a = manager.addOnDb("Ripetizioni", "Matematica", "Lun 15-18",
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
