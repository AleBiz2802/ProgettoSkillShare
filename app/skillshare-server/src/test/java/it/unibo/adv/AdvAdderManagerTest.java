package it.unibo.adv;

import it.unibo.DatabaseCore;
import it.unibo.profile.*;
import it.unibo.skill.Tag;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class AdvAdderManagerTest {
    private static final String MAIL = "alessiobizzarri@email.gb";
    private static final String USERNAME = "alessio.b";

    private AdvAdderExecutor executor;
    private AdvAdderManager manager;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        executor = new AdvAdderExecutor();
        manager = new AdvAdderManager(executor);
        registerUser(MAIL, USERNAME, "Matematica", "Fisica");
    }

    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    private void registerUser(String mail, String username, String... tagNames) {
        RegistrationExecutor registration = new RegistrationExecutor();
        Utente profile = new Utente(mail);
        profile.setUsername(username);
        registration.salva(new StoredUser(profile, "pwdHash"));

        Utente withTags = new Utente(mail);
        for (String tagName : tagNames)
            withTags.setTag(new Tag(tagName));
        registration.aggiornaUtente(mail, withTags);
    }

    private static Advert compliantAdvert() {
        Advert advert = new Advert();
        advert.setTitle("Ripetizioni");
        advert.setDescription("Analisi 1");
        advert.setTaughtSkills(List.of(new Tag("Matematica")));
        advert.setRequestedSkills(List.of(new Tag("Cucina")));
        advert.setAvailability(List.of(new TimeSlot(Weekday.MONDAY, 15 * 60, 18 * 60)));
        return advert;
    }

    @Test
    void addOnDb_compliantAdvert_savesItWithServerFields() throws Exception {
        Advert saved = manager.addOnDb(compliantAdvert(), MAIL);

        assertFalse(saved.getId().isBlank());
        assertEquals(USERNAME, saved.getAuthor());
        assertNotNull(saved.getPublicationDate());
        assertEquals(1, executor.advs().get(MAIL).size());
        assertEquals(saved.getId(), executor.advs().get(MAIL).get(0).getId());
    }

    @Test
    void addOnDb_unknownUser_throwsAuthException() {
        assertThrows(AuthException.class, () ->
                manager.addOnDb(compliantAdvert(), "sconosciuto@email.it"));
    }

    @Test
    void addOnDb_profileWithoutTags_throwsAdvExceptionAndSavesNothing() {
        registerUser("luca@email.it", "luca.v");

        AdvException thrown = assertThrows(AdvException.class, () ->
                manager.addOnDb(compliantAdvert(), "luca@email.it"));

        assertEquals(List.of(AdvError.NO_PROFILE_TAGS), thrown.getErrors());
        assertNull(executor.advs().get("luca@email.it"));
    }

    @Test
    void addOnDb_nonCompliantAdvert_throwsAdvExceptionWithAllErrorsAndSavesNothing() {
        Advert advert = compliantAdvert();
        advert.setTitle("  ");
        advert.setRequestedSkills(List.of());

        AdvException thrown = assertThrows(AdvException.class, () ->
                manager.addOnDb(advert, MAIL));

        assertEquals(List.of(AdvError.TITLE_MISSING, AdvError.REQUESTED_SKILLS_MISSING), thrown.getErrors());
        assertNull(executor.advs().get(MAIL));
    }

    @Test
    void addOnDb_skillNotInProfile_throwsAdvException() {
        Advert advert = compliantAdvert();
        advert.setTaughtSkills(List.of(new Tag("Chimica")));

        AdvException thrown = assertThrows(AdvException.class, () ->
                manager.addOnDb(advert, MAIL));

        assertEquals(List.of(AdvError.SKILL_NOT_IN_PROFILE), thrown.getErrors());
    }

    @Test
    void addOnDb_emptyDescription_savesTheAdvert() throws Exception {
        Advert advert = compliantAdvert();
        advert.setDescription(null);

        Advert saved = manager.addOnDb(advert, MAIL);

        assertEquals("", saved.getDescription());
        assertEquals(1, executor.advs().get(MAIL).size());
    }

    @Test
    void addOnDb_sameTitleTwice_savesBothWithDifferentIds() throws Exception {
        Advert first = manager.addOnDb(compliantAdvert(), MAIL);
        Advert second = manager.addOnDb(compliantAdvert(), MAIL);

        assertNotEquals(first.getId(), second.getId());
        assertEquals(2, executor.advs().get(MAIL).size());
    }

    @Test
    void addOnDb_notNormalizedFields_savesNormalizedAdvert() throws Exception {
        Advert advert = compliantAdvert();
        advert.setTitle("  Ripetizioni   di  analisi ");
        advert.setTaughtSkills(List.of(new Tag("  Matematica ")));

        Advert saved = manager.addOnDb(advert, MAIL);

        assertEquals("Ripetizioni di analisi", saved.getTitle());
        assertEquals("Matematica", saved.getTaughtSkills().get(0).getName());
        assertEquals("Ripetizioni di analisi", executor.advs().get(MAIL).get(0).getTitle());
    }
}
