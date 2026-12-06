package it.unibo.exchange;

import com.google.gwt.user.server.rpc.jakarta.AbstractRemoteServiceServlet;
import it.unibo.adv.TimeSlot;
import it.unibo.adv.Weekday;
import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import it.unibo.skill.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class ExchangeRequestServiceImplTest {
    private static final String MAIL = "a@b.it";
    private static final String LESSON_DATE = "2026-12-07";
    private static final TimeSlot SLOT = new TimeSlot(Weekday.MONDAY, 15 * 60, 18 * 60);

    private ExchangeRequestManager manager;
    private ExchangeRequestServiceImpl service;
    private HttpServletRequest request;
    private HttpSession session;

    private static void injectRequest(ExchangeRequestServiceImpl service, HttpServletRequest request) throws Exception {
        ThreadLocal<HttpServletRequest> perThreadRequest = new ThreadLocal<>();
        perThreadRequest.set(request);
        Field field = AbstractRemoteServiceServlet.class.getDeclaredField("perThreadRequest");
        field.setAccessible(true);
        field.set(service, perThreadRequest);
    }

    private static ExchangeRequest form() {
        ExchangeRequest form = new ExchangeRequest();
        form.setTimeSlot(SLOT);
        form.setLessonDate(LESSON_DATE);
        form.setInterestedSkills(List.of(new Tag("Matematica")));
        return form;
    }

    private void loginUser() {
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(anyString())).thenReturn(MAIL);
    }

    @BeforeEach
    void setUp() throws Exception {
        manager = mock(ExchangeRequestManager.class);
        request = mock(HttpServletRequest.class);
        session = mock(HttpSession.class);
        service = new ExchangeRequestServiceImpl(manager);
        injectRequest(service, request);
    }

    @Test
    void accept_usesSessionEmailAndReturnsUpdatedRequest() throws Exception {
        loginUser();
        ExchangeRequest accepted = new ExchangeRequest();
        when(manager.accept("req-1", MAIL)).thenReturn(accepted);

        assertSame(accepted, service.accept("req-1"));
        verify(manager).accept("req-1", MAIL);
    }

    @Test
    void accept_withoutSession_propagatesAuthException() throws Exception {
        when(request.getSession(false)).thenReturn(null);
        AuthException expected = new AuthException(AuthError.NOT_AUTHENTICATED);
        when(manager.accept("req-1", null)).thenThrow(expected);

        assertSame(expected, assertThrows(AuthException.class, () -> service.accept("req-1")));
        verify(manager).accept("req-1", null);
    }

    @Test
    void sendRequest_authenticatedUser_returnsRequestCreatedByManager() throws Exception {
        loginUser();
        ExchangeRequest form = new ExchangeRequest();
        ExchangeRequest created = new ExchangeRequest();
        created.setId("req-1");
        when(manager.createRequest(form, MAIL)).thenReturn(created);

        assertSame(created, service.sendRequest(form));
        verify(manager).createRequest(form, MAIL);
    }

    @Test
    void sendRequest_requesterInRequestDiffersFromSession_usesSessionEmail() throws Exception {
        loginUser();
        ExchangeRequest form = new ExchangeRequest();
        form.setStudentUsername("altroUtente");
        service.sendRequest(form);

        verify(manager).createRequest(form, MAIL);
        verifyNoMoreInteractions(manager);
        assertEquals("altroUtente", form.getStudentUsername());
    }

    @Test
    void sendRequest_managerRejectsRequest_propagatesSameException() throws ExchangeRequestException, AuthException {
        loginUser();
        ExchangeRequest form = new ExchangeRequest();
        ExchangeRequestException expected = new ExchangeRequestException();
        when(manager.createRequest(form, MAIL)).thenThrow(expected);

        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> service.sendRequest(form));
        assertSame(expected, thrown);
    }

    @Test
    void findOverlaps_authenticatedUser_returnsOverlapsOfManager() throws Exception {
        loginUser();
        ExchangeRequest overlapping = new ExchangeRequest();
        overlapping.setId("req-1");
        when(manager.findOverlaps(MAIL, SLOT, LESSON_DATE)).thenReturn(List.of(overlapping));

        assertEquals(List.of(overlapping), service.findOverlaps(SLOT, LESSON_DATE));
        verify(manager).findOverlaps(MAIL, SLOT, LESSON_DATE);
    }

    @Test
    void findOverlaps_managerRejectsLesson_propagatesSameException() throws ExchangeRequestException, AuthException {
        loginUser();
        ExchangeRequestException expected = new ExchangeRequestException();
        when(manager.findOverlaps(MAIL, SLOT, LESSON_DATE)).thenThrow(expected);

        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> service.findOverlaps(SLOT, LESSON_DATE));
        assertSame(expected, thrown);
    }

    @Test
    void findOccupiedDates_authenticatedUser_returnsDatesOfManager() throws Exception {
        loginUser();
        when(manager.findOccupiedDates(MAIL, "advert-1", SLOT, LESSON_DATE, "2026-12-20")).thenReturn(List.of(LESSON_DATE));

        assertEquals(List.of(LESSON_DATE), service.findOccupiedDates("advert-1", SLOT, LESSON_DATE, "2026-12-20"));
        verify(manager).findOccupiedDates(MAIL, "advert-1", SLOT, LESSON_DATE, "2026-12-20");
    }

    @Test
    void findOccupiedDates_managerRejectsQuery_propagatesSameException() throws ExchangeRequestException, AuthException {
        loginUser();
        ExchangeRequestException expected = new ExchangeRequestException();
        when(manager.findOccupiedDates(MAIL, "advert-1", SLOT, LESSON_DATE, "2026-12-20")).thenThrow(expected);

        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> service.findOccupiedDates("advert-1", SLOT, LESSON_DATE, "2026-12-20"));
        assertSame(expected, thrown);
    }

    @Test
    void findBlockingRequest_authenticatedUser_returnsRequestOfManager() throws Exception {
        loginUser();
        ExchangeRequest blocking = new ExchangeRequest();
        blocking.setId("req-1");
        when(manager.findBlockingRequest(MAIL, "advert-1")).thenReturn(blocking);

        assertSame(blocking, service.findBlockingRequest("advert-1"));
        verify(manager).findBlockingRequest(MAIL, "advert-1");
    }

    @Test
    void findBlockingRequest_managerFindsNothing_returnsNull() throws Exception {
        loginUser();
        when(manager.findBlockingRequest(MAIL, "advert-1")).thenReturn(null);

        assertNull(service.findBlockingRequest("advert-1"));
    }

    @Test
    void findBlockingRequest_managerRejectsUser_propagatesSameException() throws AuthException {
        loginUser();
        AuthException expected = new AuthException(AuthError.NOT_AUTHENTICATED);
        when(manager.findBlockingRequest(MAIL, "advert-1")).thenThrow(expected);

        AuthException thrown = assertThrows(AuthException.class, () -> service.findBlockingRequest("advert-1"));
        assertSame(expected, thrown);
    }

    @Test
    void getRequestForEdit_authenticatedUser_returnsRequestOfManager() throws Exception {
        loginUser();

        ExchangeRequest editable = new ExchangeRequest();
        editable.setId("req-1");

        when(manager.getRequestForEdit("req-1", MAIL)).thenReturn(editable);

        assertSame(editable, service.getRequestForEdit("req-1"));
        verify(manager).getRequestForEdit("req-1", MAIL);
    }

    @Test
    void getRequestForEdit_managerRejectsRequest_propagatesSameException() throws Exception {
        loginUser();

        ExchangeRequestException expected = new ExchangeRequestException(ExchangeRequestError.REQUEST_NOT_EDITABLE);

        when(manager.getRequestForEdit("req-1", MAIL)).thenThrow(expected);

        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> service.getRequestForEdit("req-1"));

        assertSame(expected, thrown);
    }

    @Test
    void getRequestForEdit_unauthenticatedUser_propagatesAuthException() throws Exception {
        when(request.getSession(false)).thenReturn(null);

        AuthException expected = new AuthException(AuthError.NOT_AUTHENTICATED);

        when(manager.getRequestForEdit("req-1", null)).thenThrow(expected);

        assertSame(expected, assertThrows(AuthException.class, () -> service.getRequestForEdit("req-1")));

        verify(manager).getRequestForEdit("req-1", null);
    }

    @Test
    void updateRequest_authenticatedUser_returnsRequestUpdatedByManager() throws Exception {
        loginUser();

        ExchangeRequest form = form();
        ExchangeRequest updated = new ExchangeRequest();
        updated.setId("req-1");

        when(manager.updateRequest("req-1", form, MAIL)).thenReturn(updated);

        assertSame(updated, service.updateRequest("req-1", form));

        verify(manager).updateRequest("req-1", form, MAIL);
    }

    @Test
    void updateRequest_managerRejectsRequest_propagatesSameException() throws Exception {
        loginUser();

        ExchangeRequest form = form();

        ExchangeRequestException expected = new ExchangeRequestException(ExchangeRequestError.DATE_OCCUPIED);

        when(manager.updateRequest("req-1", form, MAIL)).thenThrow(expected);

        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> service.updateRequest("req-1", form));

        assertSame(expected, thrown);
    }

    @Test
    void updateRequest_unauthenticatedUser_propagatesAuthException() throws Exception {
        when(request.getSession(false)).thenReturn(null);

        ExchangeRequest form = form();
        AuthException expected = new AuthException(AuthError.NOT_AUTHENTICATED);

        when(manager.updateRequest("req-1", form, null)).thenThrow(expected);

        assertSame(expected, assertThrows(AuthException.class, () -> service.updateRequest("req-1", form)));

        verify(manager).updateRequest("req-1", form, null);
    }

    @Test
    void reject_usesSessionEmailAndReturnsUpdatedRequest() throws Exception {
        loginUser();

        ExchangeRequest rejected = new ExchangeRequest();

        when(manager.reject("req-1", MAIL)).thenReturn(rejected);

        assertSame(rejected, service.reject("req-1"));
        verify(manager).reject("req-1", MAIL);
    }

    @Test
    void retreat_usesSessionEmailAndReturnsUpdatedRequest() throws Exception {
        loginUser();

        ExchangeRequest retreated = new ExchangeRequest();

        when(manager.retreat("req-1", MAIL)).thenReturn(retreated);

        assertSame(retreated, service.retreat("req-1"));
        verify(manager).retreat("req-1", MAIL);
    }

    @Test
    void reject_withoutSession_propagatesAuthException() throws Exception {
        when(request.getSession(false)).thenReturn(null);

        AuthException expected = new AuthException(AuthError.NOT_AUTHENTICATED);

        when(manager.reject("req-1", null)).thenThrow(expected);

        assertSame(expected, assertThrows(AuthException.class, () -> service.reject("req-1")));

        verify(manager).reject("req-1", null);
    }

    @Test
    void retreat_withoutSession_propagatesAuthException() throws Exception {
        when(request.getSession(false)).thenReturn(null);

        AuthException expected = new AuthException(AuthError.NOT_AUTHENTICATED);

        when(manager.retreat("req-1", null)).thenThrow(expected);

        assertSame(expected, assertThrows(AuthException.class, () -> service.retreat("req-1")));

        verify(manager).retreat("req-1", null);
    }

    @Test
    void getReceivedRequests_usesSessionEmailAndReturnsManagerResults() throws Exception {

        loginUser();

        ExchangeRequest exchangeRequest = new ExchangeRequest();
        exchangeRequest.setId("req-1");

        ReceivedExchangeRequest received = new ReceivedExchangeRequest(exchangeRequest, "Ripetizioni");

        when(manager.getReceivedRequests(MAIL)).thenReturn(List.of(received));

        assertEquals(List.of(received), service.getReceivedRequests());

        verify(manager).getReceivedRequests(MAIL);
    }

    @Test
    void getReceivedRequests_withoutSession_propagatesAuthException() throws Exception {

        when(request.getSession(false)).thenReturn(null);

        AuthException expected = new AuthException(AuthError.NOT_AUTHENTICATED);

        when(manager.getReceivedRequests(null)).thenThrow(expected);

        assertSame(expected, assertThrows(AuthException.class, () -> service.getReceivedRequests()));

        verify(manager).getReceivedRequests(null);
    }
}
