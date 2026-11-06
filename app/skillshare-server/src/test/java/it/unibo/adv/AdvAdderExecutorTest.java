package it.unibo.adv;

import it.unibo.DatabaseCore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class AdvAdderExecutorTest {
    private static final String MAIL = "alessiobizzarri@email.gb";

    private AdvAdderExecutor executor;

    /** Prepara un nuovo database in memoria prima di ogni test. */
    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        executor = new AdvAdderExecutor();
    }

    /** Chiude il database di test dopo ogni test. */
    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    private static Advert advert(String id) {
        Advert advert = new Advert();
        advert.setId(id);
        advert.setTitle("Annuncio1");
        return advert;
    }

    @Test
    void saveOnDb_advert_persistsItUnderTheEmail() {
        assertTrue(executor.saveOnDb(MAIL, advert("id-1")));

        assertEquals(1, executor.advs().get(MAIL).size());
        assertEquals("id-1", executor.advs().get(MAIL).get(0).getId());
    }

    @Test
    void saveOnDb_sameTitleTwice_savesBoth() {
        assertTrue(executor.saveOnDb(MAIL, advert("id-1")));
        assertTrue(executor.saveOnDb(MAIL, advert("id-2")));

        assertEquals(2, executor.advs().get(MAIL).size());
    }

    @Test
    void saveOnDb_nullAdvertOrEmail_returnsFalseAndSavesNothing() {
        assertFalse(executor.saveOnDb(MAIL, null));
        assertFalse(executor.saveOnDb(null, advert("id-1")));

        assertTrue(executor.advs().isEmpty());
    }
}
