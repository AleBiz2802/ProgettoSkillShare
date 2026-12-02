package it.unibo.exchange;

import it.unibo.adv.TimeSlot;
import it.unibo.adv.Weekday;
import it.unibo.skill.Tag;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExchangeRequestTest {
    // Il 7 dicembre 2026 è un lunedì, l'8 un martedì
    private static final TimeSlot MONDAY_SLOT = new TimeSlot(Weekday.MONDAY, 15 * 60, 18 * 60);

    private static ExchangeRequest request(TimeSlot slot, String date) {
        ExchangeRequest request = new ExchangeRequest();
        request.setTimeSlot(slot);
        request.setLessonDate(date);
        return request;
    }

    @Test
    void getLesson_slotAndDateOnSameWeekday_returnsLessonOfRequest() {
        Lesson lesson = request(MONDAY_SLOT, "2026-12-07").getLesson();

        assertEquals(Lesson.parse(MONDAY_SLOT, "2026-12-07"), lesson);
    }

    @Test
    void getLesson_missingSlot_returnsNull() {
        assertNull(request(null, "2026-12-07").getLesson());
    }

    @Test
    void getLesson_missingOrInvalidDate_returnsNull() {
        assertNull(request(MONDAY_SLOT, null).getLesson());
        assertNull(request(MONDAY_SLOT, "7 dicembre").getLesson());
    }

    @Test
    void getLesson_dateOnAnotherWeekday_returnsNull() {
        assertNull(request(MONDAY_SLOT, "2026-12-08").getLesson());
    }

    @Test
    void getLesson_afterChangingDate_followsTheRequest() {
        ExchangeRequest request = request(MONDAY_SLOT, "2026-12-07");
        request.setLessonDate("2026-12-14");

        assertEquals("2026-12-14", request.getLesson().getDate());
    }

    @Test
    void snapshot_requestModifiedAfterCreation_preservesOriginalValues() {
        Tag skill = new Tag("Matematica");

        ExchangeRequest original = request(MONDAY_SLOT, "2026-12-07");
        original.setInterestedSkills(List.of(skill));
        original.setStatus(ExchangeRequestStatus.INVALIDATED);

        ExchangeRequestSnapshot snapshot = new ExchangeRequestSnapshot(original);

        skill.setName("Fisica");
        original.setLessonDate("2026-12-14");
        original.setStatus(ExchangeRequestStatus.WAITING);

        assertEquals(MONDAY_SLOT, snapshot.getTimeSlot());
        assertEquals("2026-12-07", snapshot.getLessonDate());
        assertEquals(List.of("Matematica"), snapshot.getInterestedSkills());
        assertEquals(ExchangeRequestStatus.INVALIDATED, snapshot.getStatus());

        assertThrows(UnsupportedOperationException.class, () -> snapshot.getInterestedSkills().add("Chimica"));
    }
}
