
package it.unibo.profile;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PersonalizationExecutorTest {

    private static final String EMAIL = "prova@email.it";

    private PersonalizationExecutor executor;
    private UserAuthRepository repository;
    private Utente user;

    @BeforeEach
    void setUp() {
        repository = mock(UserAuthRepository.class);
        executor = new PersonalizationExecutor(repository);
        user = new Utente(EMAIL);
    }

    /** Verifica che se il repository torna true, anche l'esecutore torna true */
    @Test
    void aggiornaUtente_validUser_callsRepository() {
        when(repository.aggiornaUtente(EMAIL, user))
                .thenReturn(true);

        boolean result = executor.aggiornaUtente(EMAIL, user);

        assertTrue(result);
        verify(repository).aggiornaUtente(EMAIL, user);
    }
    /** Verifica che se il repository torna false, anche l'esecutore torna false */
    @Test
    void aggiornaUtente_repositoryReturnsFalse_returnsFalse() {
        when(repository.aggiornaUtente(EMAIL, user))
                .thenReturn(false);

        boolean result = executor.aggiornaUtente(EMAIL, user);

        assertFalse(result);
        verify(repository).aggiornaUtente(EMAIL, user);
    }
}