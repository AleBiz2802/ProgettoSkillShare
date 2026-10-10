package it.unibo.profile;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**Test unitari per la classe CredentialValidator
 * <p>Verifichiamo i criteri per email e password</p>
 */

public class CredentialValidatorTest {

    /**Verifica che l'email sia valida*/
    @Test
    void emailValida() {
        assertTrue(CredentialValidator.validaEmail("mario@email.it"));
    }

    /**
     * Verifica che una email senza formato corretto venga
     * considerata non valida
     */
    @Test
    void emailNonValida() {
        assertFalse(CredentialValidator.validaEmail("marioemail.it"));
    }
    /**
     * Verifica che la password abbia almeno 8 caratteri
     * di cui almeno uno speciale
     */
    @Test
    void passwordValida() {
        assertTrue(CredentialValidator.validaPassword("Mario77#"));
    }
    /** Verifica che una password senza caratteri speciali venga rifiutata */
    @Test
    void passwordNonValida() {
        assertFalse(CredentialValidator.validaPassword("Mario"));
    }
    /** Verifica che due password uguali coincidano*/
    @Test
    void passwordCoincide() {
        assertTrue(CredentialValidator.coincide("Mario77#","Mario77#"));
    }
    /** Verifica che due password diverse non coincidano */
    @Test
    void passwordNonCoincidano() {
        assertFalse(CredentialValidator.coincide("Mario77#","Giovanni33!"));
    }

}
