package it.unibo.skill;

import it.unibo.database.DatabaseCore;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TagRepositoryTest {

    private TagRepository repository;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        repository = new TagRepository();
    }

    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    @Test
    void findOrCreate_tagValido() throws TagException {
        Tag tag = repository.findOrCreate("Java");

        assertNotNull(tag);
        assertEquals("Java", tag.getName());
    }

    @Test
    void findOrCreate_tagEsistente() throws TagException {
        repository.findOrCreate("Java");

        Tag secondo = repository.findOrCreate("JAVA");

        assertEquals("Java", secondo.getName());
        assertEquals(1, repository.tags().size());
    }

    @Test
    void findOrCreate_tagConAccento() throws TagException {
        repository.findOrCreate("Città");

        Tag secondo = repository.findOrCreate("Citta");

        assertEquals("Città", secondo.getName());
        assertEquals(1, repository.tags().size());
    }

    @Test
    void findOrCreate_tagTroppoCorto() {
        TagException exception = assertThrows(TagException.class, () -> repository.findOrCreate("ab"));

        assertEquals(TagError.TOO_SHORT, exception.getError());
        assertEquals(TagError.TOO_SHORT.getMessage(), exception.getMessage());
        assertTrue(repository.tags().isEmpty());
    }

    @Test
    void findOrCreate_caratteriNonValidi() {
        TagException exception = assertThrows(TagException.class, () -> repository.findOrCreate("Java123"));

        assertEquals(TagError.INVALID_CHARACTERS, exception.getError());
        assertEquals(TagError.INVALID_CHARACTERS.getMessage(), exception.getMessage());
        assertTrue(repository.tags().isEmpty());
    }

    @Test
    void findOrCreate_null() {
        TagException exception = assertThrows(TagException.class, () -> repository.findOrCreate(null));

        assertEquals(TagError.TOO_SHORT, exception.getError());
        assertTrue(repository.tags().isEmpty());
    }

    @Test
    void suggest_prefissoValido() throws TagException {
        repository.findOrCreate("Java");
        repository.findOrCreate("JavaScript");
        repository.findOrCreate("Python");

        List<Tag> risultati = repository.suggest("jav", List.of());

        assertEquals(2, risultati.size());
        assertEquals("Java", risultati.get(0).getName());
        assertEquals("JavaScript", risultati.get(1).getName());
    }

    @Test
    void suggest_tagEsclusi() throws TagException {
        Tag java = repository.findOrCreate("Java");
        repository.findOrCreate("JavaScript");

        List<Tag> risultati = repository.suggest("jav", List.of(java));

        assertEquals(1, risultati.size());
        assertEquals("JavaScript", risultati.get(0).getName());
    }

    @Test
    void suggest_tagEquivalentiEsclusi() throws TagException {
        repository.findOrCreate("Città");
        repository.findOrCreate("Cinema");

        List<Tag> esclusi = List.of(new Tag("Citta"));

        List<Tag> risultati = repository.suggest("ci", esclusi);

        assertEquals(1, risultati.size());
        assertEquals("Cinema", risultati.get(0).getName());
    }

    @Test
    void suggest_massimoNove() throws TagException {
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
    void suggest_prefissoVuoto() throws TagException {
        repository.findOrCreate("Java");

        assertTrue(repository.suggest("", List.of()).isEmpty());
        assertTrue(repository.suggest("   ", List.of()).isEmpty());
        assertTrue(repository.suggest(null, List.of()).isEmpty());
    }

    @Test
    void suggest_ordineAlfabetico() throws TagException {
        repository.findOrCreate("JavaScript");
        repository.findOrCreate("Javadoc");
        repository.findOrCreate("Java");

        List<Tag> risultati = repository.suggest("jav", List.of());

        List<String> nomi = new ArrayList<>();

        for (Tag tag : risultati) {
            nomi.add(tag.getName());
        }

        assertEquals(List.of("Java", "Javadoc", "JavaScript"), nomi);
    }

    @Test
    void findOrCreate_spaziInterni() throws TagException {
        Tag primo = repository.findOrCreate("Java Script");
        Tag secondo = repository.findOrCreate(" Java   Script ");

        assertEquals(primo.getName(), secondo.getName());
        assertEquals(1, repository.tags().size());
    }

    @Test
    void findOrCreate_newTag_canBeCommitted() throws TagException {

        Tag tag = repository.findOrCreate("Python");
        DatabaseCore.commit();

        assertEquals("Python", tag.getName());
        assertEquals(1, repository.tags().size());
    }

    @Test
    void findOrCreate_rollbackRemovesNewTag() throws TagException {

        // Initialize the collection and persist its structure
        repository.tags();
        DatabaseCore.commit();

        // Insert without committing
        repository.findOrCreate("Python");

        // Roll back the insertion
        DatabaseCore.getDB().rollback();

        // The tag should not exist
        assertTrue(repository.tags().isEmpty());
    }

    @Test
    void listTags_catalogoVuoto() {
        List<Tag> risultati = repository.listTags();

        assertNotNull(risultati);
        assertTrue(risultati.isEmpty());
    }

    @Test
    void listTags_ordineAlfabetico() throws TagException {
        repository.findOrCreate("Python");
        repository.findOrCreate("Java");
        repository.findOrCreate("Cucina");
        repository.findOrCreate("Inglese");

        List<Tag> risultati = repository.listTags();

        List<String> nomi = new ArrayList<>();

        for (Tag tag : risultati) {
            nomi.add(tag.getName());
        }

        assertEquals(List.of("Cucina", "Inglese", "Java", "Python"), nomi);
    }

    @Test
    void listTags_restituisceTuttiITag() throws TagException {
        for (int i = 0; i < 12; i++) {
            repository.findOrCreate("Java " + lettere(i));
        }

        List<Tag> risultati = repository.listTags();

        assertEquals(12, risultati.size());

        assertEquals("Java AA", risultati.get(0).getName());
        assertEquals("Java AL", risultati.get(11).getName());
    }
}
