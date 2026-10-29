package it.unibo.skill;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class TagValidatorTest {

    @Test
    void key_tagEquivalenti() {
        assertEquals(
                TagValidator.key("  CITTÀ  "),
                TagValidator.key("citta")
        );
    }
    @Test
    void key_lettereDiverse() {
        assertNotEquals(
                TagValidator.key("Java"),
                TagValidator.key("Javo")
        );
    }
    @Test
    void normalize_spaziInterni() {
        assertEquals("Java Script",TagValidator.normalize("  Java    Script  "));
    }
    @Test
    void validate_treLettere() {
        assertNull(TagValidator.validate("Tre"));
        assertNull(TagValidator.validate("Più"));
    }
    @Test
    void validate_dueLettere() {
        assertEquals(TagError.TOO_SHORT,
                TagValidator.validate("ab"));
    }
    @Test
    void validate_vuoto() {
        assertEquals(TagError.TOO_SHORT,
                TagValidator.validate(""));
    }
}