package it.unibo.adv;

import it.unibo.skill.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

public class AdvValidatorTest {
    private static final List<Tag> PROFILE_TAGS = List.of(new Tag("Matematica"), new Tag("Java Script"));

    private static TimeSlot slot(Weekday day, int startHour, int startMinute, int endHour, int endMinute) {
        return new TimeSlot(day, startHour * 60 + startMinute, endHour * 60 + endMinute);
    }
    private static Advert compliantAdvert() {
        Advert advert = new Advert();
        advert.setTitle("Ripetizioni di matematica");
        advert.setDescription("Analisi 1");
        advert.setTaughtSkills(List.of(new Tag("Matematica")));
        advert.setRequestedSkills(List.of(new Tag("Cucina")));
        advert.setAvailability(List.of(slot(Weekday.MONDAY, 15, 0, 18, 0)));
        return advert;
    }
    private static List<String> names(List<Tag> tags) {
        return tags.stream().map(Tag::getName).toList();
    }
    /* ---------- VALIDATE ---------- */
    private static List<AdvError> validate(Advert advert) {
        return AdvValidator.validate(advert, PROFILE_TAGS);
    }
    @Test
    void validate_compliantAdvert_returnsNoErrors() {
        assertTrue(validate(compliantAdvert()).isEmpty());
    }
    /*
   validate(List<> tags) ritorna una List<AdvError>, quindi per verificare l' errore
   si verifica l'uguaglianza tra la lista con L'errore atteso e quella restituita
    */
    @Test
    void validate_missingTitle_returnsTitleMissing() {
        Advert advert = compliantAdvert();

        advert.setTitle(null);
        assertEquals(List.of(AdvError.TITLE_MISSING), validate(advert));

        advert.setTitle("   ");
        assertEquals(List.of(AdvError.TITLE_MISSING), validate(advert));
    }
    @Test
    void validate_noTaughtSkills_returnsTaughtSkillsMissing() {
        Advert advert = compliantAdvert();

        advert.setTaughtSkills(List.of());
        assertEquals(List.of(AdvError.TAUGHT_SKILLS_MISSING), validate(advert));

        advert.setTaughtSkills(List.of(new Tag("   ")));
        assertEquals(List.of(AdvError.TAUGHT_SKILLS_MISSING), validate(advert));
    }
    @Test
    void validate_skillNotInAuthorTags_returnsSkillNotInProfile() {
        Advert advert = compliantAdvert();
        advert.setTaughtSkills(List.of(new Tag("Matematica"), new Tag("COMPETENZA ASSENTE")));

        assertEquals(List.of(AdvError.SKILL_NOT_IN_PROFILE), validate(advert));
    }
    @Test
    void validate_authorWithoutTags_returnsSkillNotInProfile() {
        Advert advert = compliantAdvert();
        // In entramnbi i casi, l'autore è considerato senza tag
        assertEquals(List.of(AdvError.SKILL_NOT_IN_PROFILE), AdvValidator.validate(advert, List.of()));
        assertEquals(List.of(AdvError.SKILL_NOT_IN_PROFILE), AdvValidator.validate(advert, null));
    }
    @Test
    void validate_noRequestedSkills_returnsRequestedSkillsMissing() {
        Advert advert = compliantAdvert();

        advert.setRequestedSkills(List.of());                   // caso base di lista vuota
        assertEquals(List.of(AdvError.REQUESTED_SKILLS_MISSING), validate(advert));

        advert.setRequestedSkills(List.of(new Tag("  ")));// caso di tag con nome vuoto
        assertEquals(List.of(AdvError.REQUESTED_SKILLS_MISSING), validate(advert));

        advert.setRequestedSkills(List.of(new Tag(null))); // caso di tag con nome nullo
        assertEquals(List.of(AdvError.REQUESTED_SKILLS_MISSING), validate(advert));
    }
    @Test
    void validate_invalidRequestedSkill_returnsInvalidRequestedSkill() {
        Advert advert = compliantAdvert();

        advert.setRequestedSkills(List.of(new Tag("Cucina"), new Tag("ab")));
        assertEquals(List.of(AdvError.INVALID_REQUESTED_SKILL), validate(advert));

        advert.setRequestedSkills(List.of(new Tag("C++")));
        assertEquals(List.of(AdvError.INVALID_REQUESTED_SKILL), validate(advert));
    }
    @Test
    void validate_noAvailability_returnsAvailabilityMissing() {
        Advert advert = compliantAdvert();
        advert.setAvailability(List.of());

        assertEquals(List.of(AdvError.AVAILABILITY_MISSING), validate(advert));
    }
    @Test
    void validate_slotShorterThanMinimum_returnsTimeSlotTooShort() {
        Advert advert = compliantAdvert();
        advert.setAvailability(List.of(slot(Weekday.MONDAY, 15, 0, 15, AdvValidator.MIN_SLOT_MINUTES - AdvValidator.SLOT_STEP_MINUTES)));
        assertEquals(List.of(AdvError.TIME_SLOT_TOO_SHORT), validate(advert));
    }
    @Test
    void validate_slotNotOnFiveMinuteStep_returnsInvalidTimeSlot() {
        Advert advert = compliantAdvert();

        advert.setAvailability(List.of( // caso di eccesso dello SLOT STEP
                slot(Weekday.MONDAY, 15, 0, 15, AdvValidator.MIN_SLOT_MINUTES + AdvValidator.SLOT_STEP_MINUTES + 1))
        );
        assertEquals(List.of(AdvError.INVALID_TIME_SLOT), validate(advert));

        advert.setAvailability(List.of( // caso di difetto dello SLOT STEP
                slot(Weekday.MONDAY, 15, AdvValidator.SLOT_STEP_MINUTES - 1, 16, AdvValidator.MIN_SLOT_MINUTES))
        );
        assertEquals(List.of(AdvError.INVALID_TIME_SLOT), validate(advert));
    }
    @Test
    void validate_slotStartNotBeforeEnd_returnsInvalidTimeSlot() {
        Advert advert = compliantAdvert();

        advert.setAvailability(List.of(slot(Weekday.MONDAY, 18, 0, 15, AdvValidator.MIN_SLOT_MINUTES)));
        assertEquals(List.of(AdvError.INVALID_TIME_SLOT), validate(advert));

        advert.setAvailability(List.of(slot(Weekday.MONDAY, 15, 0, 15, 0)));
        assertEquals(List.of(AdvError.INVALID_TIME_SLOT), validate(advert));
    }
    @Test
    void validate_slotOutsideTheDay_returnsInvalidTimeSlot() {
        Advert advert = compliantAdvert();

        advert.setAvailability(List.of(new TimeSlot(Weekday.MONDAY, - AdvValidator.SLOT_STEP_MINUTES, 60)));
        assertEquals(List.of(AdvError.INVALID_TIME_SLOT), validate(advert));    // Inizio prima della giornata

        advert.setAvailability(List.of(new TimeSlot(Weekday.MONDAY, 0, AdvValidator.MINUTES_PER_DAY + AdvValidator.SLOT_STEP_MINUTES)));
        assertEquals(List.of(AdvError.INVALID_TIME_SLOT), validate(advert));    // Fine dopo la giornata
    }
    @Test
    void validate_slotWithNullDay_returnsInvalidTimeSlot() {
        Advert advert = compliantAdvert();
        advert.setAvailability(List.of(slot(null, 15, 0, 18, 0)));

        assertEquals(List.of(AdvError.INVALID_TIME_SLOT), validate(advert));
    }
    @Test
    void validate_sameSlots_returnsTimeSlotDuplicate() {
        Advert advert = compliantAdvert();
        advert.setAvailability(List.of(
                slot(Weekday.MONDAY, 15, 0, 18, 0),
                slot(Weekday.MONDAY, 15, 0, 18, 0))
        );
        assertEquals(List.of(AdvError.TIME_SLOT_DUPLICATE), validate(advert));
    }
    @Test
    void validate_overlappingSlots_returnsNoErrors() {
        Advert advert = compliantAdvert();
        advert.setAvailability(List.of(
                slot(Weekday.MONDAY, 15, 0, 18, 0),
                slot(Weekday.MONDAY, 16, 0, 19, 0))
        );
        assertTrue(validate(advert).isEmpty());
    }
    @Test
    void validate_emptyAdvert_returnsAllMissingFieldErrors() {
        assertEquals(
                List.of(AdvError.TITLE_MISSING,
                        AdvError.TAUGHT_SKILLS_MISSING,
                        AdvError.REQUESTED_SKILLS_MISSING,
                        AdvError.AVAILABILITY_MISSING),
                validate(new Advert())
        );
    }
    @Test
    void validate_notNormalizedCompliantAdvert_returnsNoErrors() {
        Advert advert = compliantAdvert();
        advert.setTitle("  Ripetizioni   di   matematica ");
        advert.setTaughtSkills(List.of(new Tag(" Java   Script ")));
        advert.setRequestedSkills(List.of(new Tag("  Cucina  ")));

        assertTrue(validate(advert).isEmpty());
    }
    /* ---------- NORMALIZE ---------- */
    @Test
    void normalize_titleWithSpaces_trimsAndCollapsesSpaces() {
        Advert advert = compliantAdvert();
        advert.setTitle("  Ripetizioni \t di   matematica  ");

        assertEquals("Ripetizioni di matematica", AdvValidator.normalize(advert).getTitle());
    }
    @Test
    void normalize_missingTitle_becomesEmpty() {
        Advert advert = compliantAdvert();
        advert.setTitle(null);

        assertEquals("", AdvValidator.normalize(advert).getTitle());
    }
    @Test
    void normalize_missingDescription_becomesEmpty() {
        Advert advert = compliantAdvert();
        advert.setDescription(null);

        assertEquals("", AdvValidator.normalize(advert).getDescription());
    }
    @Test
    void normalize_tags_normalizesNamesAndDropsBlankOnes() {
        Advert advert = compliantAdvert();
        advert.setTaughtSkills(Arrays.asList(
                new Tag("  Java    Script "),
                new Tag("   "),
                new Tag(null),
                null)
        );
        advert.setRequestedSkills(Arrays.asList(null, new Tag(" Cucina   italiana ")));
        Advert normalized = AdvValidator.normalize(advert);

        assertEquals(List.of("Java Script"), names(normalized.getTaughtSkills()));
        assertEquals(List.of("Cucina italiana"), names(normalized.getRequestedSkills()));
    }
    @Test
    void normalize_availability_dropsNullSlotsKeepingOthers() {
        Advert advert = compliantAdvert();
        TimeSlot validSlot = slot(Weekday.FRIDAY, 9, 0, 10, 0);
        advert.setAvailability(Arrays.asList(null, validSlot));

        assertEquals(List.of(validSlot), AdvValidator.normalize(advert).getAvailability());
    }
    @Test
    void normalize_advert_doesNotAffectTheOriginal() { // I dati sono passati per riferimento e la normalizzazione non deve modificare l' originale
        Advert advert = compliantAdvert();
        advert.setTitle("  Ripetizioni   di matematica ");
        advert.setTaughtSkills(List.of(new Tag(" Matematica ")));

        Advert normalized = AdvValidator.normalize(advert);

        assertNotSame(advert, normalized);
        assertEquals("  Ripetizioni   di matematica ", advert.getTitle());
        assertEquals(" Matematica ", advert.getTaughtSkills().get(0).getName());
    }
    /* ---------- IS IN PROFILE ---------- */
    @Test
    void isInProfile_skillInProfile_returnsTrue() {
        assertTrue(AdvValidator.isInProfile(PROFILE_TAGS.get(0), PROFILE_TAGS));
    }
    @Test
    void isInProfile_equivalentSkillAfterNormalization_returnsTrue() {
        assertTrue(AdvValidator.isInProfile(new Tag("  Java    Script "), PROFILE_TAGS));
    }
    @Test
    void isInProfile_skillNotInProfile_returnsFalse() {
        assertFalse(AdvValidator.isInProfile(new Tag("COMPETENZA NON PRESENTE"), PROFILE_TAGS));
    }
    @Test
    void isInProfile_equivalentESkillByCaseOrAccents_returnsTrue() {
        assertTrue(AdvValidator.isInProfile(new Tag("matematica"), PROFILE_TAGS));
        assertTrue(AdvValidator.isInProfile(new Tag(PROFILE_TAGS.get(0).getName().toLowerCase(Locale.ROOT) ), PROFILE_TAGS));
        assertTrue(AdvValidator.isInProfile(new Tag("città"), List.of(new Tag("Citta"))));
    }
}
