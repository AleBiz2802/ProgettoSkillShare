package it.unibo.profile;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;


import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class PersonalizationManagerTest {
    private PersonalizationManager personalizationManager;
    private static final String EMAIL = "prova@email.it";
    private Utente user;
    private PersonalizationExecutor executor; 

    @BeforeEach
    void setUp() {
        executor = mock(PersonalizationExecutor.class);
        personalizationManager = new PersonalizationManager(executor);
        user = new Utente(EMAIL);
    }

    /** Verifica che quando manca l'oggetto da modificare l'operazione non viene fatta */
    @Test
    void aggiornaUtente_nullUser_returnsFalse() {
       boolean result =  personalizationManager.aggiornaUtente(user,null);
       assertFalse(result);
       verifyNoInteractions(executor);

        

    }
    /** Verifica che in condizioni giuste, l'operazione viene eseguita */
    @Test
    void aggiornaUtente_validUsers_callsExecutor(){
        when(executor.aggiornaUtente(EMAIL, user)).thenReturn(true);
        boolean result = personalizationManager.aggiornaUtente(user,user);
        assertTrue(result);
        verify(executor).aggiornaUtente(EMAIL, user);
    }
    
}
