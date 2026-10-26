package it.unibo.profile;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unibo.skill.Competenza;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.util.List;

public class PersonalizationManagerTest {
    private PersonalizationManager personalizationManager;
    private static final String EMAIL = "prova@email.it";
    private Utente user;
    private Utente updatedUser;
    private PersonalizationExecutor executor; 

    @BeforeEach
    void setUp() {
        executor = mock(PersonalizationExecutor.class);
        personalizationManager = new PersonalizationManager(executor);
        user = new Utente(EMAIL);
        updatedUser = new Utente();
        updatedUser.setEmail("prova@email.it");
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
    /** Verifica che non inserisce competenze con lo stesso nome*/
    @Test
    void aggiornaDatiProfilo_competenzeDuplicate_fallisce(){
        updatedUser.replaceCompetenze(List.of(
            new Competenza("Java", "Programmazione"),
            new Competenza("JAVA", "Sviluppo software")
        ));

        boolean result = personalizationManager.aggiornaDatiProfilo(
            user, updatedUser
        );

        assertFalse(result);

        // Non deve modificare il database
        verifyNoInteractions(executor);
    }

    @Test
    void aggiornaProfiloDati_competenzeDiverse_successo() {

        updatedUser.replaceCompetenze(List.of(
            new Competenza("Java", "Programmazione"),
            new Competenza("Python", "Analisi dati")
        ));

       when(executor.aggiornaDatiProfilo(eq("prova@email.it"),eq(updatedUser))).thenReturn(true);

        boolean result = personalizationManager.aggiornaDatiProfilo(
            user, updatedUser
        );

        assertTrue(result);

        verify(executor).aggiornaDatiProfilo(
            "prova@email.it", updatedUser
        );
    }
     @Test
    void aggiornaDatiProfilo_competenzeVuote_successo() {

        updatedUser.replaceCompetenze(List.of());

        when(executor.aggiornaDatiProfilo(
            anyString(), eq(updatedUser)
        )).thenReturn(true);

        boolean result = personalizationManager.aggiornaDatiProfilo(
            user, updatedUser
        );

        assertTrue(result);
    }

    @Test
    void aggiornaDatiProfilo_utenteNonAutenticato_fallisce() {

        boolean result = personalizationManager.aggiornaDatiProfilo(null, updatedUser );

        assertFalse(result);
        verifyNoInteractions(executor);
    }
    
}
