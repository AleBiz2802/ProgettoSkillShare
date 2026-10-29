package it.unibo.skill;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;


public class TagValidatorTest {
    private TagValidator validator;

    @BeforeEach
    void setUp() {
        validator = new TagValidator();
    }


    @Test
    void normalize_spaziInterni() {
        assertEquals("Java Script",validator.normalize("  Java    Script  "));
    }

    @Test
    void validate_treLettere() {
        assertNull(validator.validateTag("Tre"));
        assertNull(validator.validateTag("Più"));
    }

    @Test
    void validate_dueLettere() {
        assertEquals(TagError.TOO_SHORT,
                validator.validateTag("ab"));
    }

    @Test
    void validate_vuoto() {
        assertEquals(TagError.TOO_SHORT,
                validator.validateTag(""));
    }

    @Test
    void key_tagEquivalenti() {
        assertEquals(
                validator.key("  CITTÀ  "),
                validator.key("citta")
        );
    }

    @Test
    void key_lettereDiverse() {
        assertNotEquals(
                validator.key("Java"),
                validator.key("Javo")
        );
    }
    
}
