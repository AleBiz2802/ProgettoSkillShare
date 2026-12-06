package it.unibo.booking;

import it.unibo.adv.*;
import it.unibo.exchange.*;
import it.unibo.profile.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookingManagerTest {

    private static final String EMAIL = "utente@email.it";
    private static final String USERNAME = "utente";

    private UserRepository users;
    private AdvArchiveInterface archive;
    private ExchangeRequestRepository exchanges;

    private BookingManager manager;

    private ExchangeRequest createRequest(String id,String student,String teacher,LocalDate date,ExchangeRequestStatus status) {

        ExchangeRequest request = new ExchangeRequest();

        request.setId(id);
        request.setAdvertId("adv-" + id);
        request.setStudentUsername(student);
        request.setTeacherUsername(teacher);
        request.setLessonDate(date.toString());

        request.setTimeSlot(new TimeSlot(
            Lesson.weekdayOf(date.toString()),
            600,
            660
        ));

        UpdateReason reason = Arrays.stream(UpdateReason.values())
            .filter(candidate -> candidate.getStatus() == status)
            .findFirst()
            .orElseThrow();
        request.record(new ExchangeRequestUpdate(new Date(), reason));

        return request;
    }

    private Advert createAdvert(String id) {
        Advert advert = new Advert();

        advert.setId(id);
        advert.setTitle("Lezioni di Java");

        return advert;
    }

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        archive = mock(AdvArchiveInterface.class);
        exchanges = mock(ExchangeRequestRepository.class);

        manager = new BookingManager(users, archive, exchanges);
    }

    private void loginUser() throws AuthException {
        User user = new User(EMAIL);
        user.setUsername(USERNAME);

        when(users.requireProfile(EMAIL)).thenReturn(user);
    }

    @Test
    void getAllBookings_userIsStudent_returnsCorrectBooking()
            throws AuthException {

        loginUser();

        ExchangeRequest request = createRequest(
            "req-1",
            USERNAME,
            "insegnante",
            LocalDate.now().plusDays(1),
            ExchangeRequestStatus.ACCEPTED
        );

        when(exchanges.findAcceptedRequestsByUser(USERNAME))
            .thenReturn(List.of(request));

        when(archive.searchAnyAdvertById(request.getAdvertId()))
            .thenReturn(createAdvert(request.getAdvertId()));

        List<Booking> result = manager.getAllBookings(EMAIL);

        assertEquals(1, result.size());

        Booking booking = result.get(0);

        assertEquals(request.getId(), booking.getRequestId());
        assertEquals(request.getAdvertId(), booking.getAdvertId());
        assertEquals("Lezioni di Java", booking.getAdvertTitle());
        assertEquals("insegnante", booking.getCounterpartyUsername());
        assertEquals(request.getLessonDate(), booking.getLessonDate());
        assertEquals(request.getTimeSlot(), booking.getTimeSlot());
        assertEquals(BookingRole.STUDENT, booking.getRole());
        assertEquals(BookingStatus.ACCEPTED, booking.getStatus());
    }
    @Test
    void getAllBookings_userIsTeacher_returnsCorrectRole()
            throws AuthException {

        loginUser();

        ExchangeRequest request = createRequest(
            "req-1",
            "studente",
            USERNAME,
            LocalDate.now().plusDays(1),
            ExchangeRequestStatus.ACCEPTED
        );

        when(exchanges.findAcceptedRequestsByUser(USERNAME))
            .thenReturn(List.of(request));

        when(archive.searchAnyAdvertById(request.getAdvertId()))
            .thenReturn(createAdvert(request.getAdvertId()));

        Booking booking = manager.getAllBookings(EMAIL).get(0);

        assertEquals(BookingRole.TEACHER, booking.getRole());
        assertEquals("studente", booking.getCounterpartyUsername());
    }
    @Test
    void getAllBookings_endedLesson_returnsCompletedStatus()
            throws AuthException {

        loginUser();

        ExchangeRequest request = createRequest(
            "req-1",
            USERNAME,
            "insegnante",
            LocalDate.now().minusDays(1),
            ExchangeRequestStatus.ACCEPTED
        );

        when(exchanges.findAcceptedRequestsByUser(USERNAME))
            .thenReturn(List.of(request));

        when(archive.searchAnyAdvertById(request.getAdvertId()))
            .thenReturn(createAdvert(request.getAdvertId()));

        Booking booking = manager.getAllBookings(EMAIL).get(0);

        assertEquals(BookingStatus.COMPLETED, booking.getStatus());
    }
    @Test
    void getAllBookings_multipleRoles_returnsAllBookings()
            throws AuthException {

        loginUser();

        ExchangeRequest first = createRequest(
            "req-1",
            USERNAME,
            "insegnante",
            LocalDate.now().plusDays(1),
            ExchangeRequestStatus.ACCEPTED
        );

        ExchangeRequest second = createRequest(
            "req-2",
            "studente",
            USERNAME,
            LocalDate.now().minusDays(1),
            ExchangeRequestStatus.ACCEPTED
        );

        when(exchanges.findAcceptedRequestsByUser(USERNAME))
            .thenReturn(List.of(first, second));

        when(archive.searchAnyAdvertById(first.getAdvertId()))
            .thenReturn(createAdvert(first.getAdvertId()));

        when(archive.searchAnyAdvertById(second.getAdvertId()))
            .thenReturn(createAdvert(second.getAdvertId()));

        List<Booking> result = manager.getAllBookings(EMAIL);

        assertEquals(2, result.size());

        assertTrue(result.stream().anyMatch(booking ->
            booking.getRole() == BookingRole.STUDENT
            && booking.getStatus() == BookingStatus.ACCEPTED
        ));

        assertTrue(result.stream().anyMatch(booking ->
            booking.getRole() == BookingRole.TEACHER
            && booking.getStatus() == BookingStatus.COMPLETED
        ));
    }
    @Test
    void getAllBookings_noExchanges_returnsEmptyList()
            throws AuthException {

        loginUser();

        when(exchanges.findAcceptedRequestsByUser(USERNAME))
            .thenReturn(List.of());

        assertTrue(manager.getAllBookings(EMAIL).isEmpty());

        verifyNoInteractions(archive);
    }
    @Test
    void getAllBookings_removedAdvert_preservesBooking()
            throws AuthException {

        loginUser();

        ExchangeRequest request = createRequest(
            "req-1",
            USERNAME,
            "insegnante",
            LocalDate.now().minusDays(1),
            ExchangeRequestStatus.ACCEPTED
        );

        Advert advert = createAdvert(request.getAdvertId());
        advert.setStatus(AdvertStatus.REMOVED);

        when(exchanges.findAcceptedRequestsByUser(USERNAME))
            .thenReturn(List.of(request));

        when(archive.searchAnyAdvertById(request.getAdvertId()))
            .thenReturn(advert);

        List<Booking> result = manager.getAllBookings(EMAIL);

        assertEquals(1, result.size());
        assertEquals(advert.getTitle(), result.get(0).getAdvertTitle());
    }
    @Test
    void getAllBookings_missingAdvert_preservesBooking()
            throws AuthException {

        loginUser();

        ExchangeRequest request = createRequest(
            "req-1",
            USERNAME,
            "insegnante",
            LocalDate.now().minusDays(1),
            ExchangeRequestStatus.ACCEPTED
        );

        when(exchanges.findAcceptedRequestsByUser(USERNAME))
            .thenReturn(List.of(request));

        when(archive.searchAnyAdvertById(request.getAdvertId()))
            .thenReturn(null);

        List<Booking> result = manager.getAllBookings(EMAIL);

        assertEquals(1, result.size());
        assertEquals(request.getId(), result.get(0).getRequestId());
        assertEquals(
            "Annuncio non disponibile",
            result.get(0).getAdvertTitle()
        );
    }
    @Test
    void getAllBookings_unauthenticatedUser_throwsAuthException()
            throws AuthException {

        when(users.requireProfile(null))
            .thenThrow(new AuthException(AuthError.NOT_AUTHENTICATED));

        AuthException thrown = assertThrows(
            AuthException.class,
            () -> manager.getAllBookings(null)
        );

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());

        verifyNoInteractions(exchanges, archive);
    }

    @Test
    void getChatContacts_differentRolesAndStatuses_returnsAllContacts()
            throws AuthException {

        loginUser();

        ExchangeRequest first = createRequest(
            "req-1",
            USERNAME,
            "marco",
            LocalDate.now(),
            ExchangeRequestStatus.ACCEPTED
        );

        ExchangeRequest second = createRequest(
            "req-2",
            "giulia",
            USERNAME,
            LocalDate.now(),
            ExchangeRequestStatus.WAITING
        );

        ExchangeRequest third = createRequest(
            "req-3",
            USERNAME,
            "luca",
            LocalDate.now(),
            ExchangeRequestStatus.REJECTED
        );

        when(exchanges.findRequestsByUser(USERNAME))
            .thenReturn(List.of(first, second, third));

        List<String> contacts = manager.getChatContacts(EMAIL);

        assertEquals(3, contacts.size());

        assertEquals(
            Set.of("marco", "giulia", "luca"),
            new HashSet<>(contacts)
        );
    }
    @Test
    void getChatContacts_multipleRequestsWithSameUser_removesDuplicates()
            throws AuthException {

        loginUser();

        ExchangeRequest first = createRequest(
            "req-1",
            USERNAME,
            "marco",
            LocalDate.now(),
            ExchangeRequestStatus.ACCEPTED
        );

        ExchangeRequest second = createRequest(
            "req-2",
            "marco",
            USERNAME,
            LocalDate.now(),
            ExchangeRequestStatus.WAITING
        );

        when(exchanges.findRequestsByUser(USERNAME))
            .thenReturn(List.of(first, second));

        assertEquals(
            List.of("marco"),
            manager.getChatContacts(EMAIL)
        );
    }
    @Test
    void getChatContacts_noRequests_returnsEmptyList()
            throws AuthException {

        loginUser();

        when(exchanges.findRequestsByUser(USERNAME))
            .thenReturn(List.of());

        assertTrue(manager.getChatContacts(EMAIL).isEmpty());
    }
    @Test
    void getChatContacts_unauthenticatedUser_throwsAuthException()
            throws AuthException {

        when(users.requireProfile(null))
            .thenThrow(new AuthException(AuthError.NOT_AUTHENTICATED));

        AuthException thrown = assertThrows(
            AuthException.class,
            () -> manager.getChatContacts(null)
        );

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());

        verifyNoInteractions(exchanges);
    }
}