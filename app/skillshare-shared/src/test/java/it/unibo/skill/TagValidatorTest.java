package it.unibo.skill;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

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
    void findEquivalent_nameWithDifferentCaseAccentsAndSpaces_returnsCandidate() {
        Tag city = new Tag("Città");
        assertSame(city, TagValidator.findEquivalent(List.of(new Tag("Java"), city), "  CITTA "));
    }
    @Test
    void findEquivalent_severalEquivalentTags_returnsFirst() {
        Tag first = new Tag("Java");
        Tag second = new Tag("java");
        assertSame(first, TagValidator.findEquivalent(List.of(first, second), "JAVA"));
    }
    @Test
    void findEquivalent_noEquivalentTag_returnsNull() {
        assertNull(TagValidator.findEquivalent(List.of(new Tag("Java")), "Javo"));
        assertNull(TagValidator.findEquivalent(List.of(), "Java"));
    }
    @Test
    void findEquivalent_nullAndNamelessCandidates_areIgnored() {
        Tag java = new Tag("Java");
        assertSame(java, TagValidator.findEquivalent(Arrays.asList(null, new Tag(null), java), "java"));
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