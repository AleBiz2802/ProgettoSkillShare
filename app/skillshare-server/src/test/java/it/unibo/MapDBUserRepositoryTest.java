package it.unibo;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class MapDBUserRepositoryTest {

    private UserRepository repository;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        repository = new MapDBUserRepository();
    }

    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    @Test
    void salvaUtente() {
        Utente utente = new Utente("mario@email.it");

        boolean risultato = repository.salva(utente);

        assertTrue(risultato);
    }

    @Test
    void rifiutaEmailDuplicata() {
        Utente primo = new Utente("mario@email.it");
        Utente secondo = new Utente("mario@email.it");

        assertTrue(repository.salva(primo));
        assertFalse(repository.salva(secondo));
    }

    @Test
    void trovaUtentePerEmail() {
        Utente utente = new Utente("mario@email.it");
        repository.salva(utente);

        Utente trovato = repository.trovaPerEmail("mario@email.it");

        assertNotNull(trovato);
        assertEquals("mario@email.it", trovato.getEmail());
    }

    @Test
    void emailConMaiuscoleSonoConsiderateUguali() {
        Utente utente = new Utente("Mario@Email.IT");

        assertTrue(repository.salva(utente));

        Utente trovato = repository.trovaPerEmail("mario@email.it");

        assertNotNull(trovato);
        assertEquals("mario@email.it", trovato.getEmail());
    }
}