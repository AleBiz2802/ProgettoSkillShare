package it.unibo.booking;

import it.unibo.exchange.Lesson;
import it.unibo.adv.TimeSlot;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BookingFilterTest {

    private Booking first;
    private Booking second;
    private Booking third;
    private Booking fourth;

    private List<Booking> bookings;

    private Booking createBooking(
            String id,
            String advertId,
            String username,
            String date,
            int startTime,
            BookingRole role,
            BookingStatus status) {

        return new Booking(
                id,
                advertId,
                "Annuncio " + advertId,
                username,
                date,
                new TimeSlot(
                        Lesson.weekdayOf(date),
                        startTime,
                        startTime + 60
                ),
                role,
                status
        );
    }

    @BeforeEach
    void setUp() {

        first = createBooking(
                "req-1", "adv-1", "marco",
                "2026-12-10", 600,
                BookingRole.STUDENT,
                BookingStatus.ACCEPTED
        );

        second = createBooking(
                "req-2", "adv-2", "giulia",
                "2026-12-15", 840,
                BookingRole.TEACHER,
                BookingStatus.ACCEPTED
        );

        third = createBooking(
                "req-3", "adv-1", "luca",
                "2026-12-05", 540,
                BookingRole.STUDENT,
                BookingStatus.COMPLETED
        );

        fourth = createBooking(
                "req-4", "adv-3", "marco",
                "2026-12-10", 480,
                BookingRole.TEACHER,
                BookingStatus.COMPLETED
        );

        bookings = new ArrayList<>(
                List.of(first, second, third, fourth)
        );
    }
    @Test
    void filter_emptyCriteria_returnsAllBookings() {

        List<Booking> result = BookingFilter.filter(
                bookings,
                BookingSearchCriteria.empty()
        );

        assertEquals(4, result.size());
        assertTrue(result.containsAll(bookings));
    }
    @Test
    void filter_studentRole_returnsOnlyStudentBookings(){
        BookingSearchCriteria criteria = new BookingSearchCriteria(Set.of(BookingRole.STUDENT),Set.of(),Set.of(),Set.of(),null,null);

        assertEquals(List.of(third, first),BookingFilter.filter(bookings, criteria));
    }
    @Test
    void filter_completedStatus_returnsOnlyCompletedBookings() {

        BookingSearchCriteria criteria = new BookingSearchCriteria(Set.of(),Set.of(BookingStatus.COMPLETED),Set.of(),Set.of(),null,null
        );

        assertEquals(List.of(third, fourth),BookingFilter.filter(bookings, criteria));
    }
    @Test
    void filter_username_returnsMatchingCounterparties() {

        BookingSearchCriteria criteria = new BookingSearchCriteria(Set.of(),Set.of(),Set.of("marco"),Set.of(),null,null
        );

        assertEquals(List.of(fourth, first),BookingFilter.filter(bookings, criteria)
        );
    }
    @Test
    void filter_advertId_returnsMatchingBookings() {

        BookingSearchCriteria criteria = new BookingSearchCriteria(
                Set.of(),
                Set.of(),
                Set.of(),
                Set.of("adv-1"),
                null,
                null
        );

        assertEquals(List.of(third, first),BookingFilter.filter(bookings, criteria)
        );
    }
    @Test
    void filter_dateRange_includesBothBoundaries() {

        BookingSearchCriteria criteria = new BookingSearchCriteria(
                Set.of(),
                Set.of(),
                Set.of(),
                Set.of(),
                "2026-12-05",
                "2026-12-10"
        );

        assertEquals(List.of(third, fourth, first),BookingFilter.filter(bookings, criteria)
        );
    }
    @Test
    void filter_startDateOnly_returnsBookingsFromDate() {

        BookingSearchCriteria criteria = new BookingSearchCriteria(
                Set.of(),
                Set.of(),
                Set.of(),
                Set.of(),
                "2026-12-10",
                null
        );

        assertEquals(List.of(fourth, first, second),BookingFilter.filter(bookings, criteria)
        );
    }
    @Test
    void filter_endDateOnly_returnsBookingsUntilDate() {

        BookingSearchCriteria criteria = new BookingSearchCriteria(
                Set.of(),
                Set.of(),
                Set.of(),
                Set.of(),
                null,
                "2026-12-10"
        );

        assertEquals(List.of(third, fourth, first),BookingFilter.filter(bookings, criteria)
        );
    }
    @Test
    void filter_multipleUsernames_appliesOrLogic() {

        BookingSearchCriteria criteria = new BookingSearchCriteria(
                Set.of(),
                Set.of(),
                Set.of("marco", "giulia"),
                Set.of(),
                null,
                null
        );

        assertEquals(List.of(fourth, first, second),BookingFilter.filter(bookings, criteria)
        );
    }
    @Test
    void filter_multipleAdvertIds_appliesOrLogic() {

        BookingSearchCriteria criteria = new BookingSearchCriteria(
                Set.of(),
                Set.of(),
                Set.of(),
                Set.of("adv-1", "adv-3"),
                null,
                null
        );

        assertEquals(List.of(third, fourth, first),BookingFilter.filter(bookings, criteria)
        );
    }
    @Test
    void filter_multipleCriteria_appliesAndLogic() {

        BookingSearchCriteria criteria = new BookingSearchCriteria(
                Set.of(BookingRole.STUDENT),
                Set.of(BookingStatus.ACCEPTED),
                Set.of("marco", "luca"),
                Set.of("adv-1"),
                "2026-12-01",
                "2026-12-15"
        );

        assertEquals(List.of(first),BookingFilter.filter(bookings, criteria)
        );
    }
    @Test
    void filter_noMatchingBookings_returnsEmptyList() {

        BookingSearchCriteria criteria = new BookingSearchCriteria(
                Set.of(),
                Set.of(),
                Set.of("utenteSconosciuto"),
                Set.of(),
                null,
                null
        );

        assertTrue(BookingFilter.filter(bookings, criteria).isEmpty());
    }
    @Test
    void filter_emptyBookingList_returnsEmptyList() {

        assertTrue(BookingFilter.filter(List.of(),BookingSearchCriteria.empty()).isEmpty());
    }
    @Test
    void filter_sortsBookingsByDateAndStartTime() {

        List<Booking> result = BookingFilter.filter(
                bookings,
                BookingSearchCriteria.empty()
        );

        assertEquals(
                List.of(third, fourth, first, second),
                result
        );
    }
    @Test
    void filter_doesNotModifyOriginalList() {

        List<Booking> original = new ArrayList<>(bookings);

        BookingFilter.filter(bookings,BookingSearchCriteria.empty());

        assertEquals(original, bookings);
    }
    @Test
    void criteria_invalidStartDate_throwsException() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new BookingSearchCriteria(
                        Set.of(), Set.of(),
                        Set.of(), Set.of(),
                        "invalid-date", null
                )
        );
    }
    @Test
    void criteria_invalidEndDate_throwsException() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new BookingSearchCriteria(
                        Set.of(), Set.of(),
                        Set.of(), Set.of(),
                        null, "invalid-date"
                )
        );
    }
    @Test
    void criteria_startDateAfterEndDate_throwsException() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new BookingSearchCriteria(
                        Set.of(), Set.of(),
                        Set.of(), Set.of(),
                        "2026-12-15",
                        "2026-12-01"
                )
        );
    }
}