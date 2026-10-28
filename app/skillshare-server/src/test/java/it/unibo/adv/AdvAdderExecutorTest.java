package it.unibo.adv;

import it.unibo.DatabaseCore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AdvAdderExecutorTest {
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

    /** Verifica:
     * Il corretto salvataggio sul db
     * L'impedimento del salvataggio di un annuncio con lo stesso titolo
     * */
    @Test
    void salvaAnnuncio_AnnuncioPresente() {
        Advert advert = new Advert("alessiobizzarri@email.gb");
        advert.setTitolo("Annuncio1");
        boolean risultato = executor.saveOnDb(advert);
        boolean risultato1 = executor.saveOnDb(advert);
        assertTrue(risultato);
        assertFalse(risultato1);
    }


}
