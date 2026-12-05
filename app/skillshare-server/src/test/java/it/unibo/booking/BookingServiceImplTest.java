package it.unibo.booking;

import com.google.gwt.user.server.rpc.jakarta.AbstractRemoteServiceServlet;

import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookingServiceImplTest {

    private static final String EMAIL = "utente@email.it";

    private BookingManager manager;
    private BookingServiceImpl service;
    private HttpServletRequest request;
    private HttpSession session;

    private static void injectRequest(
            BookingServiceImpl service,
            HttpServletRequest request) throws Exception {

        ThreadLocal<HttpServletRequest> perThreadRequest =
                new ThreadLocal<>();

        perThreadRequest.set(request);

        Field field = AbstractRemoteServiceServlet.class
                .getDeclaredField("perThreadRequest");

        field.setAccessible(true);
        field.set(service, perThreadRequest);
    }

    private void loginUser() {
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(EMAIL);
    }

    @BeforeEach
    void setUp() throws Exception {

        manager = mock(BookingManager.class);
        request = mock(HttpServletRequest.class);
        session = mock(HttpSession.class);

        service = new BookingServiceImpl(manager);

        injectRequest(service, request);
    }

    // GET ALL BOOKINGS

    @Test
    void getAllBookings_authenticatedUser_returnsBookings()
            throws AuthException {

        loginUser();

        List<Booking> bookings = List.of(new Booking());

        when(manager.getAllBookings(EMAIL))
                .thenReturn(bookings);

        assertSame(bookings, service.getAllBookings(EMAIL));

        verify(manager).getAllBookings(EMAIL);
    }

    @Test
    void getAllBookings_noBookings_returnsEmptyList()
            throws AuthException {

        loginUser();

        when(manager.getAllBookings(EMAIL))
                .thenReturn(List.of());

        assertTrue(service.getAllBookings(EMAIL).isEmpty());

        verify(manager).getAllBookings(EMAIL);
    }

    @Test
    void getAllBookings_unauthenticatedUser_propagatesAuthException()
            throws AuthException {

        when(request.getSession(false)).thenReturn(null);

        AuthException expected =
                new AuthException(AuthError.NOT_AUTHENTICATED);

        when(manager.getAllBookings(null))
                .thenThrow(expected);

        AuthException thrown = assertThrows(
                AuthException.class,
                () -> service.getAllBookings(null)
        );

        assertSame(expected, thrown);

        verify(manager).getAllBookings(null);
    }

    // GET CHAT CONTACTS

    @Test
    void getChatContacts_authenticatedUser_returnsContacts()
            throws AuthException {

        loginUser();

        List<String> contacts = List.of("marco", "giulia");

        when(manager.getChatContacts(EMAIL))
                .thenReturn(contacts);

        assertSame(contacts, service.getChatContacts());

        verify(manager).getChatContacts(EMAIL);
    }

    @Test
    void getChatContacts_noContacts_returnsEmptyList()
            throws AuthException {

        loginUser();

        when(manager.getChatContacts(EMAIL))
                .thenReturn(List.of());

        assertTrue(service.getChatContacts().isEmpty());

        verify(manager).getChatContacts(EMAIL);
    }

    @Test
    void getChatContacts_unauthenticatedUser_propagatesAuthException()
            throws AuthException {

        when(request.getSession(false)).thenReturn(null);

        AuthException expected =
                new AuthException(AuthError.NOT_AUTHENTICATED);

        when(manager.getChatContacts(null))
                .thenThrow(expected);

        AuthException thrown = assertThrows(
                AuthException.class,
                () -> service.getChatContacts()
        );

        assertSame(expected, thrown);

        verify(manager).getChatContacts(null);
    }
}