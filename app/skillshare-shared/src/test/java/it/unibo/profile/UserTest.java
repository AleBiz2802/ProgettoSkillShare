package it.unibo.profile;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**Test che riguardano la classe utente
 * <p></p>
 */

public class UserTest{
    /**Test per nuovo campo 'competenze' nella classe utente
 * <p>Verifichiamo che l'arraylist viene creata alla creazione dell'utente</p>
 */
    @Test
    void new_User_Has_Empty_Tag_List(){
        User utente = new User("mario@email.it");
        assertNotNull(utente.getTag());
        assertTrue(utente.getTag().isEmpty());
    }
}
