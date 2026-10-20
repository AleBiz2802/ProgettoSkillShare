package it.unibo.profile;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**Test che riguardano la classe utente
 * <p></p>
 */

public class UtenteTest {
    /**Test per nuovo campo 'competenze' nella classe utente
 * <p>Verifichiamo che l'arraylist viene creata alla creazione dell'utente</p>
 */
    @Test
    void new_User_Has_Empty_Tag_List(){
        Utente utente = new Utente("mario@email.it");
        assertNotNull(utente.getCompetenze());
        assertTrue(utente.getCompetenze().isEmpty());
    }
}
