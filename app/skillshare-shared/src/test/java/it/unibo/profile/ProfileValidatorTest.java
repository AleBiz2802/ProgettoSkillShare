package it.unibo.profile;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProfileValidatorTest {

    @Test
    void emptyBiographyIsValid() {
        assertNull(ProfileValidator.validateBio(""));
    }

    @Test
    void nullBiographyIsValid() {
        assertNull(ProfileValidator.validateBio(null));
    }

    @Test
    void biographyWithinLimitIsValid() {
        String bio = "Amo programmare e imparare nuove competenze.";

        assertNull(ProfileValidator.validateBio(bio));
    }

    @Test
    void biographyAtMaximumLengthIsValid() {
        String bio = "a".repeat(ProfileValidator.MAX_BIO_LENGTH);

        assertNull(ProfileValidator.validateBio(bio));
    }

    @Test
    void biographyExceedingLimitIsRejected() {
        String bio = "a".repeat(ProfileValidator.MAX_BIO_LENGTH + 1);

        assertEquals(
            ProfileError.BIO_TOO_LONG,
            ProfileValidator.validateBio(bio)
        );
    }
}
