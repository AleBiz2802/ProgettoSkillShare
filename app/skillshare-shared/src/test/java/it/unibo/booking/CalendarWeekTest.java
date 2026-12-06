package it.unibo.booking;

import java.util.Calendar;
import java.util.Date;

import org.junit.jupiter.api.Test;

import it.unibo.adv.Weekday;

import static org.junit.jupiter.api.Assertions.*;

class CalendarWeekTest {

    private Date createDate(int year, int month, int day) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month - 1, day, 12, 0, 0);
        return calendar.getTime();
    }

    @Test
    void constructor_wednesday_calculatesMonday() {
        CalendarWeek week = new CalendarWeek(createDate(2026, 12, 9));

        assertEquals(createDate(2026, 12, 7),week.getMonday());
    }

    @Test
    void constructor_sunday_calculatesMondayOfSameWeek() {
        CalendarWeek week = new CalendarWeek(
                createDate(2026, 12, 13)
        );

        assertEquals(
                createDate(2026, 12, 7),
                week.getMonday()
        );
    }

    @Test
    void constructor_monday_keepsSameDate() {
        Date monday = createDate(2026, 12, 7);

        CalendarWeek week = new CalendarWeek(monday);

        assertEquals(monday, week.getMonday());
    }

    @Test
    void getDate_returnsCorrectWeekdayDate() {
        CalendarWeek week = new CalendarWeek(
                createDate(2026, 12, 7)
        );

        assertEquals(
                createDate(2026, 12, 10),
                week.getDate(Weekday.THURSDAY)
        );
    }

    @Test
    void getSunday_returnsLastDayOfWeek() {
        CalendarWeek week = new CalendarWeek(
                createDate(2026, 12, 9)
        );

        assertEquals(
                createDate(2026, 12, 13),
                week.getSunday()
        );
    }

    @Test
    void previousWeek_movesSevenDaysBackward() {
        CalendarWeek week = new CalendarWeek(
                createDate(2026, 12, 9)
        );

        week.previousWeek();

        assertEquals(
                createDate(2026, 11, 30),
                week.getMonday()
        );
    }

    @Test
    void nextWeek_movesSevenDaysForward() {
        CalendarWeek week = new CalendarWeek(
                createDate(2026, 12, 9)
        );

        week.nextWeek();

        assertEquals(
                createDate(2026, 12, 14),
                week.getMonday()
        );
    }

    @Test
    void navigation_nextThenPrevious_returnsOriginalWeek() {
        CalendarWeek week = new CalendarWeek(
                createDate(2026, 12, 9)
        );

        Date originalMonday = week.getMonday();

        week.nextWeek();
        week.previousWeek();

        assertEquals(originalMonday, week.getMonday());
    }

    @Test
    void contains_dateWithinWeek_returnsTrue() {
        CalendarWeek week = new CalendarWeek(
                createDate(2026, 12, 9)
        );

        assertTrue(week.contains("2026-12-10"));
    }

    @Test
    void contains_weekBoundaries_returnsTrue() {
        CalendarWeek week = new CalendarWeek(
                createDate(2026, 12, 9)
        );

        assertTrue(week.contains("2026-12-07"));
        assertTrue(week.contains("2026-12-13"));
    }

    @Test
    void contains_dateOutsideWeek_returnsFalse() {
        CalendarWeek week = new CalendarWeek(
                createDate(2026, 12, 9)
        );

        assertFalse(week.contains("2026-12-06"));
        assertFalse(week.contains("2026-12-14"));
    }

    @Test
    void contains_afterWeekNavigation_usesUpdatedWeek() {
        CalendarWeek week = new CalendarWeek(
                createDate(2026, 12, 9)
        );

        week.nextWeek();

        assertFalse(week.contains("2026-12-10"));
        assertTrue(week.contains("2026-12-15"));
    }

    @Test
    void week_crossingMonthBoundary() {
        CalendarWeek week = new CalendarWeek(
                createDate(2026, 12, 2)
        );

        assertEquals(
                createDate(2026, 11, 30),
                week.getMonday()
        );

        assertEquals(
                createDate(2026, 12, 6),
                week.getSunday()
        );

        assertTrue(week.contains("2026-11-30"));
        assertTrue(week.contains("2026-12-01"));
    }

    @Test
    void week_crossingYearBoundary() {
        CalendarWeek week = new CalendarWeek(
                createDate(2027, 1, 1)
        );

        assertEquals(
                createDate(2026, 12, 28),
                week.getMonday()
        );

        assertEquals(
                createDate(2027, 1, 3),
                week.getSunday()
        );

        assertTrue(week.contains("2026-12-31"));
        assertTrue(week.contains("2027-01-01"));
    }

    @Test
    void week_leapYear_handlesFebruary29() {
        CalendarWeek week = new CalendarWeek(
                createDate(2024, 2, 29)
        );

        assertEquals(
                createDate(2024, 2, 26),
                week.getMonday()
        );

        assertEquals(
                createDate(2024, 3, 3),
                week.getSunday()
        );

        assertTrue(week.contains("2024-02-29"));
    }

    @Test
    void contains_invalidDate_returnsFalse() {
        CalendarWeek week = new CalendarWeek(
                createDate(2026, 12, 9)
        );

        assertFalse(week.contains(null));
        assertFalse(week.contains("invalid-date"));
        assertFalse(week.contains("2026-12-32"));
    }

    @Test
    void constructor_doesNotModifyOriginalDate() {
        Date original = createDate(2026, 12, 9);

        new CalendarWeek(original);

        assertEquals(
                createDate(2026, 12, 9),
                original
        );
    }

    @Test
    void getMonday_returnsDefensiveCopy() {
        CalendarWeek week = new CalendarWeek(
                createDate(2026, 12, 9)
        );

        Date monday = week.getMonday();
        monday.setTime(0);

        assertEquals(
                createDate(2026, 12, 7),
                week.getMonday()
        );
    }
}