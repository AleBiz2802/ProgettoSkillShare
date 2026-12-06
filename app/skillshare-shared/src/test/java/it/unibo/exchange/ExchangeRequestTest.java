package it.unibo.exchange;

import it.unibo.adv.TimeSlot;
import it.unibo.adv.Weekday;
import org.junit.jupiter.api.Test;

import java.util.Date;
import java.util.List;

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
    private static ExchangeRequest requestWithUpdates() {
        ExchangeRequest request = new ExchangeRequest();
        request.record(new ExchangeRequestUpdate(new Date(1000), UpdateReason.SENT));
        request.record(new ExchangeRequestUpdate(new Date(2000), UpdateReason.MODIFIED));
        request.record(new ExchangeRequestUpdate(new Date(3000), UpdateReason.ACCEPTED));
        return request;
    }

    @Test
    void getStatus_requestWithUpdates_returnsStatusOfLastUpdate() {
        assertEquals(ExchangeRequestStatus.ACCEPTED, requestWithUpdates().getStatus());
    }
    @Test
    void getSentAt_requestWithUpdates_returnsInstantOfFirstUpdate() {
        assertEquals(new Date(1000), requestWithUpdates().getSentAt());
    }
    @Test
    void getUpdatedAt_requestWithUpdates_returnsInstantOfLastUpdate() {
        assertEquals(new Date(3000), requestWithUpdates().getUpdatedAt());
    }
    @Test
    void getStatusSentAtAndUpdatedAt_requestWithOneUpdate_returnStatusAndInstantOfIt() {
        ExchangeRequest request = new ExchangeRequest();
        request.record(new ExchangeRequestUpdate(new Date(1000), UpdateReason.SENT));

        assertEquals(ExchangeRequestStatus.WAITING, request.getStatus());
        assertEquals(new Date(1000), request.getSentAt());
        assertEquals(new Date(1000), request.getUpdatedAt());
    }
    @Test
    void getStatusSentAtAndUpdatedAt_requestWithoutUpdates_returnNull() {
        ExchangeRequest request = new ExchangeRequest();

        assertNull(request.getStatus());
        assertNull(request.getSentAt());
        assertNull(request.getUpdatedAt());
    }
    @Test
    void record_update_addsItAtTheEndOfTheUpdates() {
        ExchangeRequest request = requestWithUpdates();
        ExchangeRequestUpdate update = new ExchangeRequestUpdate(new Date(4000), UpdateReason.TEACHER_BUSY);

        request.record(update);

        assertEquals(4, request.getUpdates().size());
        assertSame(update, request.getUpdates().get(3));
        assertEquals(ExchangeRequestStatus.INVALIDATED, request.getStatus());
        assertEquals(new Date(4000), request.getUpdatedAt());
    }
    @Test
    void getUpdates_requestWithUpdates_returnsThemInOrderOfRecording() {
        List<UpdateReason> reasons = requestWithUpdates().getUpdates()
                .stream()
                .map(ExchangeRequestUpdate::getReason)
                .toList();

        assertEquals(List.of(UpdateReason.SENT, UpdateReason.MODIFIED, UpdateReason.ACCEPTED), reasons);
    }
    @Test
    void getUpdates_modifyingTheReturnedList_throwsUnsupportedOperationException() {
        ExchangeRequest request = requestWithUpdates();
        ExchangeRequestUpdate update = new ExchangeRequestUpdate(new Date(4000), UpdateReason.REJECTED);

        assertThrows(UnsupportedOperationException.class, () -> request.getUpdates().add(update));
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
}
