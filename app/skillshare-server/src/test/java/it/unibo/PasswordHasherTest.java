package it.unibo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordHasherTest {

    @Test
    void samePasswordWithDifferentSaltsProducesDifferentHashes() {
        String password = "MySecurePassword123!";

        String firstHash = PasswordHasher.hashPassword(password);
        String secondHash = PasswordHasher.hashPassword(password);

        assertNotEquals(firstHash, secondHash);
    }

    @Test
    void verifyReturnsTrueForCorrectPasswordAndFalseForWrongPassword() {
        String password = "MySecurePassword123!";
        String wrongPassword = "WrongPassword123!";
        String storedHash = PasswordHasher.hashPassword(password);

        assertTrue(PasswordHasher.verifyPassword(password, storedHash));
        assertFalse(PasswordHasher.verifyPassword(wrongPassword, storedHash));
    }
}
