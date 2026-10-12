package it.unibo.profile;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PasswordHasherTest { // pattern nome: metodo_condizione_esito
    private static final String SEP = ":";
    private static final String PASSWORD = "PasswordTest0210";

    private static char[] getCharPwd() {
        return PASSWORD.toCharArray();
    }
    /** Hash valido in cui un carattere della parte indicata (1 = salt, 2 = hash) viene compromesso */
    private static String tamperPart(int index) {
        String[] parts = PasswordHasher.hash(getCharPwd()).split(SEP);
        char tamperedChar = parts[index].charAt(0) == 'A' ? 'B' : 'A';
        parts[index] = tamperedChar + parts[index].substring(1);
        return String.join(SEP, parts);
    }

    // hash()
    @Test
    void hash_samePasswordDifferentSalt_differentHash() {
        String ph1 = PasswordHasher.hash(getCharPwd());
        String ph2 = PasswordHasher.hash(getCharPwd());
        assertNotEquals(ph1, ph2);                              // hash diversi perché il salt è diverso
        assertNotEquals(ph1.split(SEP)[1], ph2.split(SEP)[1]);  // salt diversi
    }
    @Test
    void hash_doesNotContainPlainPassword() {
        assertFalse(PasswordHasher.hash(getCharPwd()).contains(PASSWORD));
    }
    @Test
    void hash_leavesPasswordArrayUnchanged() {
        char[] password = getCharPwd();
        PasswordHasher.hash(password);
        assertArrayEquals(getCharPwd(), password);
    }

    // verify()
    @Test
    void verify_correctPassword_returnsTrue() {
        String h = PasswordHasher.hash(getCharPwd());
        assertTrue(PasswordHasher.verify(getCharPwd(), h));
    }
    @ParameterizedTest
    @ValueSource(strings = {"password1", "password123", "pabsDFgjksnsd3323"})
    void verify_wrongPassword_returnsFalse(String pwd) {
        String wrongPwd = PasswordHasher.hash(getCharPwd());
        assertFalse(PasswordHasher.verify(pwd.toCharArray(), wrongPwd));
    }
    @Test
    void verify_tamperedHash_returnsFalse() {
        assertFalse(PasswordHasher.verify(getCharPwd(), tamperPart(2)));
    }
    @Test
    void verify_tamperedSalt_returnsFalse() {
        assertFalse(PasswordHasher.verify(getCharPwd(), tamperPart(1)));
    }
    @Test
    void verify_nullArguments_returnFalse() {
        String hash = PasswordHasher.hash(getCharPwd());
        assertFalse(PasswordHasher.verify(null, hash));
        assertFalse(PasswordHasher.verify(getCharPwd(), null));
    }
    @ParameterizedTest
    @ValueSource(strings = {"", "parola a caso", "1 2", "1 3,4", "DD/MM/YYYY"})
    void verify_malformedStoredHash_returnsFalse(String malformed) {
        assertFalse(PasswordHasher.verify(getCharPwd(), malformed));
    }
}
