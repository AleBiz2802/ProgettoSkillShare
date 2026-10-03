package it.unibo;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test unitari per MapDBUserRepository.
 *
 * I test vengono eseguiti usando DatabaseCore in modalità test,
 * quindi il database viene creato in memoria RAM e non modifica
 * il database reale del progetto.
 */

public class MapDBUserRepositoryTest {

    private UserRepository repository;

    /**Prepara un nuovo database in memoria prima di ogni test*/
    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        repository = new MapDBUserRepository();
    }
    /**Chiude il database di test dopo ogni test*/
    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }
    /**Verifica il corretto salvataggio di un nuovo utente*/
    @Test
    void salvaUtente() {
        Utente utente = new Utente("mario@email.it");

        boolean risultato = repository.salva(utente);

        assertTrue(risultato);
    }
    /**Verifica che una email già presente venga rifiutata*/
    @Test
    void rifiutaEmailDuplicata() {
        Utente primo = new Utente("mario@email.it");
        Utente secondo = new Utente("mario@email.it");

        assertTrue(repository.salva(primo));
        assertFalse(repository.salva(secondo));
    }
    /**Verifica la ricerca di un utente tramite email*/
    @Test
    void trovaUtentePerEmail() {
        Utente utente = new Utente("mario@email.it");
        repository.salva(utente);

        Utente trovato = repository.trovaPerEmail("mario@email.it");

        assertNotNull(trovato);
        assertEquals("mario@email.it", trovato.getEmail());
    }
    /**Verifica la normalizzazione di maiuscole e spazi nell'email*/
    @Test
    void emailConMaiuscoleSonoConsiderateUguali() {
        Utente utente = new Utente(" Mario@Email.IT ");

        assertTrue(repository.salva(utente));

        Utente trovato = repository.trovaPerEmail("mario@email.it");

        assertNotNull(trovato);
        assertEquals("mario@email.it", trovato.getEmail());
    }
}