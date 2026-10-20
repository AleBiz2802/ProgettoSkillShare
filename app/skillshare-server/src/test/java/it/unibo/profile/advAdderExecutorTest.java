package it.unibo.profile;

import it.unibo.DatabaseCore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class advAdderExecutorTest {
    private advAdderExecutor executor;

    /** Prepara un nuovo database in memoria prima di ogni test. */
    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        executor = new advAdderExecutor();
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
        Annuncio annuncio = new Annuncio("alessiobizzarri@email.gb");
        annuncio.setTitolo("Annuncio1");
        boolean risultato = executor.saveOnDb(annuncio);
        boolean risultato1 = executor.saveOnDb(annuncio);
        assertTrue(risultato);
        assertFalse(risultato1);
    }


}
