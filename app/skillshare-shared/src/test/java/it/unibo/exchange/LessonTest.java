package it.unibo.exchange;

import it.unibo.adv.TimeSlot;
import it.unibo.adv.Weekday;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class LessonTest {
    // Il 7 e il 14 dicembre 2026 sono lunedì; l'8 è martedì
    private static final String MONDAY = "2026-12-07";
    private static final String NEXT_MONDAY = "2026-12-14";
    private static final String TUESDAY = "2026-12-08";
    /** Lunedì, dalle 15:00 alle 18:00 */
    private static final TimeSlot AFTERNOON = new TimeSlot(Weekday.MONDAY, 15 * 60, 18 * 60);

    private static Lesson lesson(TimeSlot slot, String date) {
        Lesson lesson = Lesson.parse(slot, date);
        assertNotNull(lesson);
        return lesson;
    }
    private static Lesson mondayFrom(int startMinute, int endMinute) {
        return lesson(new TimeSlot(Weekday.MONDAY, startMinute, endMinute), MONDAY);
    }

    @Test
    void parse_slotAndDateOnSameWeekday_returnsLesson() {
        Lesson lesson = Lesson.parse(AFTERNOON, MONDAY);

        assertNotNull(lesson);
        assertSame(AFTERNOON, lesson.getSlot());
        assertEquals(MONDAY, lesson.getDate());
        assertEquals(Weekday.MONDAY, lesson.getWeekday());
    }
    @Test
    void parse_nullSlot_returnsNull() {
        assertNull(Lesson.parse(null, MONDAY));
    }
    @Test
    void parse_slotWithoutDay_returnsNull() {
        assertNull(Lesson.parse(new TimeSlot(null, 15 * 60, 18 * 60), MONDAY));
    }
    @Test
    void parse_dateOnAnotherWeekday_returnsNull() {
        assertNull(Lesson.parse(AFTERNOON, TUESDAY));
    }
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"2026-02-30", "2026-12-32", "20261207", "2026/12/07", "abcd-ef-gh"})
    void weekdayOf_invalidDate_returnsNull(String date) {
        assertNull(Lesson.weekdayOf(date));
    }
    @Test
    void weekdayOf_existingDates_returnsWeekday() {
        assertEquals(Weekday.MONDAY, Lesson.weekdayOf(MONDAY));
        assertEquals(Weekday.THURSDAY, Lesson.weekdayOf("2024-02-29"));
        assertEquals(Weekday.SUNDAY, Lesson.weekdayOf("2026-12-13"));
    }
    @Test
    void isIsoFormat_wellFormedDate_isTrue() {
        assertTrue(Lesson.isIsoFormat("2026-02-30"));
        assertFalse(Lesson.isIsoFormat("2026-2-3"));
    }
    @Test
    void overlaps_partiallyIntersectedLessons_isTrueBothWays() {
        Lesson first = mondayFrom(15 * 60, 18 * 60);
        Lesson second = mondayFrom(17 * 60, 19 * 60);

        assertTrue(first.overlaps(second));
        assertTrue(second.overlaps(first));
    }
    @Test
    void overlaps_lessonContainedInAnother_isTrue() {
        assertTrue(mondayFrom(15 * 60, 18 * 60).overlaps(mondayFrom(16 * 60, 17 * 60)));
    }
    @Test
    void overlaps_lessonStartingWhenAnotherEnds_isFalse() {
        Lesson first = mondayFrom(15 * 60, 18 * 60);
        Lesson second = mondayFrom(18 * 60, 19 * 60);

        assertFalse(first.overlaps(second));
        assertFalse(second.overlaps(first));
    }
    @Test
    void overlaps_sameSlotOnAnotherDate_isFalse() {
        assertFalse(lesson(AFTERNOON, MONDAY).overlaps(lesson(AFTERNOON, NEXT_MONDAY)));
    }
    @Test
    void hasStarted_nowBeforeStart_isFalse() {
        assertFalse(lesson(AFTERNOON, MONDAY).hasStarted(MONDAY, 15 * 60 - 1));
    }
    @Test
    void hasStarted_nowAtStart_isTrue() {
        assertTrue(lesson(AFTERNOON, MONDAY).hasStarted(MONDAY, 15 * 60));
    }
    @Test
    void hasStarted_nowAfterStart_isTrue() {
        assertTrue(lesson(AFTERNOON, MONDAY).hasStarted(MONDAY, 16 * 60));
    }
    @Test
    void hasStarted_todayIsAfterLessonDate_isTrue() {
        assertTrue(lesson(AFTERNOON, MONDAY).hasStarted(TUESDAY, 0));
    }
    @Test
    void hasStarted_todayIsBeforeLessonDate_isFalse() {
        assertFalse(lesson(AFTERNOON, NEXT_MONDAY).hasStarted(MONDAY, 23 * 60 + 59));
    }
    @Test
    void hasEnded_nowBeforeEnd_isFalse() {
        assertFalse(lesson(AFTERNOON, MONDAY).hasEnded(MONDAY, 18 * 60 - 1));
    }
    @Test
    void hasEnded_nowAtEnd_isTrue() {
        assertTrue(lesson(AFTERNOON, MONDAY).hasEnded(MONDAY, 18 * 60));
    }
    @Test
    void hasEnded_nowAfterEnd_isTrue() {
        assertTrue(lesson(AFTERNOON, MONDAY).hasEnded(MONDAY, 19 * 60));
    }

    @Test
    void hasEnded_todayIsAfterLessonDate_isTrue() {
        assertTrue(lesson(AFTERNOON, MONDAY).hasEnded(TUESDAY, 0));
    }
    @Test
    void hasEnded_todayIsBeforeLessonDate_isFalse() {
        assertFalse(lesson(AFTERNOON, NEXT_MONDAY).hasEnded(MONDAY, 23 * 60 + 59));
    }
    @Test
    void equals_sameSlotAndDate_isEqualWithSameHashCode() {
        Lesson first = lesson(AFTERNOON, MONDAY);
        Lesson second = lesson(new TimeSlot(Weekday.MONDAY, 15 * 60, 18 * 60), MONDAY);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }
    @Test
    void equals_differentDateOrSlot_isNotEqual() {
        Lesson lesson = lesson(AFTERNOON, MONDAY);

        assertNotEquals(lesson, lesson(AFTERNOON, NEXT_MONDAY));
        assertNotEquals(lesson, mondayFrom(15 * 60, 17 * 60));
    }
}
