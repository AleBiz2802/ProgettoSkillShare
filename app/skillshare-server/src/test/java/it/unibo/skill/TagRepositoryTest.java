
package it.unibo.skill;

import it.unibo.DatabaseCore;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TagRepositoryTest {

    private TagRepository repository;
    private TagValidator validator;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        repository = new TagRepository();
        validator = new TagValidator();
    }

    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    @Test
    void findOrCreate_tagValido() {
        Tag tag = repository.findOrCreate("Java");

        assertNotNull(tag);
        assertEquals("Java", tag.getNome());
    }

    @Test
    void findOrCreate_tagEsistente() {
        repository.findOrCreate("Java");

        Tag secondo = repository.findOrCreate("JAVA");

        assertEquals("Java", secondo.getNome());
        assertEquals(1, repository.tags().size());
    }

    @Test
    void findOrCreate_tagConAccento() {
        repository.findOrCreate("Città");

        Tag secondo = repository.findOrCreate("Citta");

        assertEquals("Città", secondo.getNome());
        assertEquals(1, repository.tags().size());
    }

    @Test
    void findOrCreate_tagTroppoCorto() {
        IllegalArgumentException exception = 
        assertThrows(IllegalArgumentException.class,() -> repository.findOrCreate("abc"));

        assertEquals(TagError.TOO_SHORT.getMessage(), exception.getMessage());

        assertTrue(repository.tags().isEmpty());
    }

    @Test
    void findOrCreate_caratteriNonValidi() {
        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,() -> repository.findOrCreate("Java123"));

        assertEquals(TagError.INVALID_CHARACTERS.getMessage(),exception.getMessage());

        assertTrue(repository.tags().isEmpty());
    }

    @Test
    void findOrCreate_null() {
        assertThrows(IllegalArgumentException.class,() -> repository.findOrCreate(null));

        assertTrue(repository.tags().isEmpty());
    }

    @Test
    void suggest_prefissoValido() {
        repository.findOrCreate("Java");
        repository.findOrCreate("JavaScript");
        repository.findOrCreate("Python");

        List<Tag> risultati = repository.suggest("jav", List.of());

        assertEquals(2, risultati.size());

        assertEquals("Java", risultati.get(0).getNome());
        assertEquals("JavaScript", risultati.get(1).getNome());
    }

    @Test
    void suggest_tagEsclusi() {
        Tag java = repository.findOrCreate("Java");
        repository.findOrCreate("JavaScript");

        List<Tag> risultati = repository.suggest("jav", List.of(java));

        assertEquals(1, risultati.size());
        assertEquals("JavaScript", risultati.get(0).getNome());
    }

    @Test
    void suggest_tagEquivalentiEsclusi() {
        repository.findOrCreate("Città");
        repository.findOrCreate("Cinema");

        List<Tag> esclusi = List.of(new Tag("Citta"));

        List<Tag> risultati = repository.suggest("ci", esclusi);

        assertEquals(1, risultati.size());
        assertEquals("Cinema", risultati.get(0).getNome());
    }

    @Test
    void suggest_massimoNove() {
        for (int i = 0; i < 12; i++) {
            repository.findOrCreate("Java " + lettere(i));
        }

        List<Tag> risultati = repository.suggest("Java", List.of());

        assertEquals(9, risultati.size());
    }

    private String lettere(int i) {
        return "A" + (char) ('A' + i);
    }

    @Test
    void suggest_prefissoVuoto() {
        repository.findOrCreate("Java");

        assertTrue(repository.suggest("", List.of()).isEmpty());

        assertTrue(repository.suggest("   ", List.of()).isEmpty());

        assertTrue(repository.suggest(null, List.of()).isEmpty());
    }

    @Test
    void suggest_ordineAlfabetico() {
        repository.findOrCreate("JavaScript");
        repository.findOrCreate("Javadoc");
        repository.findOrCreate("Java");

        List<Tag> risultati = repository.suggest("jav", List.of());

        List<String> nomi = new ArrayList<>();

        for (Tag tag : risultati) {
            nomi.add(tag.getNome());
        }

        assertEquals(List.of("Java", "Javadoc", "JavaScript"),nomi);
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

    @Test
    void findOrCreate_spaziInterni() {
        Tag primo = repository.findOrCreate("Java Script");
        Tag secondo = repository.findOrCreate(" Java   Script ");

        assertEquals(primo.getNome(), secondo.getNome());
        assertEquals(1, repository.tags().size());
    }

}
