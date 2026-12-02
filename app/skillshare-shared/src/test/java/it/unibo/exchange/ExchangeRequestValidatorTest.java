package it.unibo.exchange;

import it.unibo.adv.TimeSlot;
import it.unibo.adv.Weekday;
import it.unibo.skill.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExchangeRequestValidatorTest {
    // Il 7 dicembre 2026 è un lunedì
    private static final String MONDAY_DATE = "2026-12-07";
    private static final TimeSlot MONDAY_SLOT = new TimeSlot(Weekday.MONDAY, 15 * 60, 18 * 60);

    private static ExchangeRequest compliantRequest() {
        ExchangeRequest request = new ExchangeRequest();
        request.setAdvertId("advert-1");
        request.setTimeSlot(MONDAY_SLOT);
        request.setLessonDate(MONDAY_DATE);
        request.setInterestedSkills(List.of(new Tag("Matematica")));
        request.setInitialMessage("Ciao, vorrei imparare");
        return request;
    }

    private static List<ExchangeRequestError> validate(ExchangeRequest request) {
        return ExchangeRequestValidator.validate(request);
    }

    private static List<String> names(List<Tag> tags) {
        return tags.stream().map(Tag::getName).toList();
    }

    private static Weekday weekdayOf(LocalDate date) {
        return Weekday.valueOf(date.getDayOfWeek().name());
    }

    private static TimeSlot slotOn(Weekday day) {
        return new TimeSlot(day, 15 * 60, 18 * 60);
    }

    @Test
    void validate_compliantRequest_returnsNoErrors() {
        assertTrue(validate(compliantRequest()).isEmpty());
    }

    @Test
    void validate_missingAdvertId_returnsInvalidRequest() {
        ExchangeRequest request = compliantRequest();

        request.setAdvertId(null);
        assertEquals(List.of(ExchangeRequestError.INVALID_REQUEST), validate(request));

        request.setAdvertId("   ");
        assertEquals(List.of(ExchangeRequestError.INVALID_REQUEST), validate(request));
    }

    @Test
    void validate_missingTimeSlot_returnsTimeSlotMissing() {
        ExchangeRequest request = compliantRequest();

        request.setTimeSlot(null);
        assertEquals(List.of(ExchangeRequestError.TIME_SLOT_MISSING), validate(request));

        request.setTimeSlot(new TimeSlot(null, 15 * 60, 18 * 60));
        assertEquals(List.of(ExchangeRequestError.TIME_SLOT_MISSING), validate(request));
    }

    @ParameterizedTest
    @ValueSource(strings = {"07/12/2026", "2026-1-07", "2026-12-7", "20261207", " 2026-12-07", "2026-12-07 ", "abcd-ef-gh", "٢٠٢٦-١٢-٠٧", "2026-13-01", "2026-00-10", "2026-12-00", "2026-12-32", "2026-04-31", "2026-02-29", "1900-02-29", "2100-02-29", "0000-01-03", "1899-12-31", "1500-02-29"})
    void validate_malformedOrNonexistentDate_returnsInvalidLessonDate(String date) {
        ExchangeRequest request = compliantRequest();
        request.setLessonDate(date);

        assertEquals(List.of(ExchangeRequestError.INVALID_LESSON_DATE), validate(request));
    }

    @Test
    void validate_dateOnDifferentWeekdayThanSlot_returnsInvalidLessonDate() {
        ExchangeRequest request = compliantRequest();
        request.setLessonDate("2026-12-08");

        assertEquals(List.of(ExchangeRequestError.INVALID_LESSON_DATE), validate(request));
    }

    @Test
    void validate_everyDayOfManyYears_acceptsOnlyTheMatchingWeekday() {
        for (LocalDate date = LocalDate.of(1999, 1, 1); date.isBefore(LocalDate.of(2101, 1, 1)); date = date.plusDays(1)) {
            Weekday matching = weekdayOf(date);
            Weekday other = Weekday.values()[(matching.ordinal() + 1) % Weekday.values().length];
            ExchangeRequest request = compliantRequest();
            request.setLessonDate(date.toString());

            request.setTimeSlot(slotOn(matching));
            assertTrue(validate(request).isEmpty(), date.toString());

            request.setTimeSlot(slotOn(other));
            assertEquals(List.of(ExchangeRequestError.INVALID_LESSON_DATE), validate(request), date.toString());
        }
    }

    @Test
    void validate_noInterestedSkills_returnsInterestSkillsMissing() {
        ExchangeRequest request = compliantRequest();

        request.setInterestedSkills(List.of());
        assertEquals(List.of(ExchangeRequestError.INTEREST_SKILLS_MISSING), validate(request));

        request.setInterestedSkills(Arrays.asList(null, new Tag("   "), new Tag(null)));
        assertEquals(List.of(ExchangeRequestError.INTEREST_SKILLS_MISSING), validate(request));
    }

    @Test
    void validate_missingMessage_returnsMessageMissing() {
        ExchangeRequest request = compliantRequest();

        request.setInitialMessage(null);
        assertEquals(List.of(ExchangeRequestError.MESSAGE_MISSING), validate(request));

        request.setInitialMessage("   ");
        assertEquals(List.of(ExchangeRequestError.MESSAGE_MISSING), validate(request));
    }

    @Test
    void validate_emptyRequest_returnsAllErrorsInFieldOrder() {
        assertEquals(List.of(ExchangeRequestError.INVALID_REQUEST, ExchangeRequestError.TIME_SLOT_MISSING, ExchangeRequestError.INVALID_LESSON_DATE, ExchangeRequestError.INTEREST_SKILLS_MISSING, ExchangeRequestError.MESSAGE_MISSING), validate(new ExchangeRequest()));
    }

    @Test
    void validateLesson_missingSlotAndDate_returnsBothErrors() {
        assertEquals(List.of(ExchangeRequestError.TIME_SLOT_MISSING, ExchangeRequestError.INVALID_LESSON_DATE), ExchangeRequestValidator.validateLesson(null, null));
    }

    @Test
    void validateEditableFields_validFields_returnsNoErrors() {
        assertTrue(ExchangeRequestValidator.validateEditableFields(MONDAY_SLOT, MONDAY_DATE, List.of(new Tag("Matematica")))
                .isEmpty());
    }

    @Test
    void validateEditableFields_invalidFields_returnsAllErrors() {
        assertEquals(List.of(ExchangeRequestError.TIME_SLOT_MISSING, ExchangeRequestError.INVALID_LESSON_DATE, ExchangeRequestError.INTEREST_SKILLS_MISSING), ExchangeRequestValidator.validateEditableFields(null, null, null));
    }

    @Test
    void normalize_message_isTrimmedOrEmptyIfMissing() {
        ExchangeRequest request = compliantRequest();

        request.setInitialMessage("  Ciao  ");
        assertEquals("Ciao", ExchangeRequestValidator.normalize(request).getInitialMessage());

        request.setInitialMessage(null);
        assertEquals("", ExchangeRequestValidator.normalize(request).getInitialMessage());
    }

    @Test
    void normalize_interestedSkills_dropsNullAndNamelessTagsKeepingTheOthers() {
        ExchangeRequest request = compliantRequest();
        request.setInterestedSkills(Arrays.asList(new Tag("Matematica"), null, new Tag("  "), new Tag(null), new Tag(" Fisica ")));

        assertEquals(List.of("Matematica", " Fisica "), names(ExchangeRequestValidator.normalize(request)
                .getInterestedSkills()));
    }

    @Test
    void normalize_request_keepsOtherFieldsAndLeavesOriginalUntouched() {
        ExchangeRequest request = compliantRequest();
        request.setId("request-1");
        request.setStudentUsername("studente");
        request.setTeacherUsername("docente");
        request.setOfferedSkills(List.of(new Tag("Cucina")));
        request.setStatus(ExchangeRequestStatus.ACCEPTED);
        request.setInitialMessage("  Ciao  ");
        ExchangeRequest normalized = ExchangeRequestValidator.normalize(request);

        assertNotSame(request, normalized);
        assertEquals("request-1", normalized.getId());
        assertEquals("advert-1", normalized.getAdvertId());
        assertEquals("studente", normalized.getStudentUsername());
        assertEquals("docente", normalized.getTeacherUsername());
        assertEquals(MONDAY_SLOT, normalized.getTimeSlot());
        assertEquals(MONDAY_DATE, normalized.getLessonDate());
        assertEquals(List.of("Cucina"), names(normalized.getOfferedSkills()));
        assertEquals(ExchangeRequestStatus.ACCEPTED, normalized.getStatus());
        assertEquals("  Ciao  ", request.getInitialMessage());
    }

    @Test
    void compatibleSkills_skillsInRequestedSkills_returnsThemWithProfileNames() {
        List<Tag> offered = ExchangeRequestValidator.compatibleSkills(List.of(new Tag("Cucina"), new Tag("Chitarra")), List.of(new Tag("Cucina"), new Tag("Giardinaggio")));
        assertEquals(List.of("Cucina"), names(offered));
    }

    @Test
    void compatibleSkills_equivalentTagWithDifferentCase_returnsNameOfProfile() {
        List<Tag> offered = ExchangeRequestValidator.compatibleSkills(List.of(new Tag("  cUCINA ")), List.of(new Tag("Cucina")));
        assertEquals(1, offered.size());
        assertEquals(new Tag("  cUCINA ").getName(), offered.get(0).getName());
    }

    @Test
    void compatibleSkills_duplicateSkills_returnsThemOnce() {
        List<Tag> offered = ExchangeRequestValidator.compatibleSkills(List.of(new Tag("Cucina"), new Tag("cucina")), List.of(new Tag("Cucina")));
        assertEquals(1, offered.size());
    }

    @Test
    void compatibleSkills_noSkillInRequestedSkills_returnsEmptyList() {
        assertTrue(ExchangeRequestValidator.compatibleSkills(List.of(new Tag("Chitarra")), List.of(new Tag("Cucina")))
                .isEmpty());
    }

    @Test
    void compatibleSkills_nullOrNamelessTags_areIgnoredAndDoNotThrowExceptions() {
        List<Tag> skills = Arrays.asList(null, new Tag(null), new Tag("  "), new Tag("Cucina"));
        assertEquals(List.of("Cucina"), names(ExchangeRequestValidator.compatibleSkills(skills, List.of(new Tag("Cucina")))));
    }

    @Test
    void compatibleSkills_nullLists_returnEmptyList() {
        assertTrue(ExchangeRequestValidator.compatibleSkills(null, List.of(new Tag("Cucina"))).isEmpty());
        assertTrue(ExchangeRequestValidator.compatibleSkills(List.of(new Tag("Cucina")), null).isEmpty());
    }
}