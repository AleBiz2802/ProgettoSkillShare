package it.unibo.profile;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**Test unitari per la classe CredentialValidator
 * <p>Verifichiamo i criteri per email e password</p>
 */

public class CredentialValidatorTest {

    @Test
    void isValidEmail_wellFormedEmail_returnsTrue() {
        assertTrue(CredentialValidator.isValidEmail("mario@email.it"));
    }

    @Test
    void isValidEmail_missingAt_returnsFalse() {
        assertFalse(CredentialValidator.isValidEmail("marioemail.it"));
    }

    @Test
    void isCompliantPassword_eightCharsWithSpecialChar_returnsTrue() {
        assertTrue(CredentialValidator.isCompliantPassword("Mario77#"));
    }

    @Test
    void isCompliantPassword_tooShortWithoutSpecialChar_returnsFalse() {
        assertFalse(CredentialValidator.isCompliantPassword("Mario"));
    }

    @Test
    void passwordsMatch_identicalPasswords_returnsTrue() {
        assertTrue(CredentialValidator.passwordsMatch("Mario77#", "Mario77#"));
    }

    @Test
    void passwordsMatch_differentPasswords_returnsFalse() {
        assertFalse(CredentialValidator.passwordsMatch("Mario77#", "Giovanni33!"));
    }
}
