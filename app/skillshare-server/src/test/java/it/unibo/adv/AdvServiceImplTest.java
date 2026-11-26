package it.unibo.adv;

import com.google.gwt.user.server.rpc.jakarta.AbstractRemoteServiceServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class AdvServiceImplTest {
    private static final String MAIL = "a@b.it";

    private AdvManager manager;
    private AdvServiceImpl service;
    private HttpServletRequest request;
    private HttpSession session;

    private static void injectRequest(AdvServiceImpl service, HttpServletRequest request) throws Exception {
        ThreadLocal<HttpServletRequest> perThreadRequest = new ThreadLocal<>();
        perThreadRequest.set(request);
        Field field = AbstractRemoteServiceServlet.class.getDeclaredField("perThreadRequest");
        field.setAccessible(true);
        field.set(service, perThreadRequest);
    }

    private void loginUser() {
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(anyString())).thenReturn(MAIL);
    }

    @BeforeEach
    void setUp() throws Exception {
        manager = mock(AdvManager.class);
        request = mock(HttpServletRequest.class);
        session = mock(HttpSession.class);
        service = new AdvServiceImpl(manager);
        injectRequest(service, request);
    }

    @Test
    void publish_authenticatedUser_delegatesToManagerWithSessionEmail() throws Exception {
        loginUser();
        Advert adv = new Advert();
        Advert savedAdv = new Advert();
        when(manager.publish(adv, MAIL)).thenReturn(savedAdv);

        assertSame(savedAdv, service.publish(adv));
    }

    @Test
    void publish_noSession_delegatesToManagerWithNullEmail() throws Exception {
        when(request.getSession(false)).thenReturn(null);
        Advert adv = new Advert();
        service.publish(adv);

        verify(manager).publish(adv, null);
    }

    @Test
    void publish_nonCompliantAdvert_propagatesAdvException() throws Exception {
        loginUser();
        when(manager.publish(any(), eq(MAIL))).thenThrow(new AdvException(List.of(AdvError.TITLE_MISSING)));

        AdvException thrown = assertThrows(AdvException.class, () -> service.publish(new Advert()));
        assertEquals(List.of(AdvError.TITLE_MISSING), thrown.getErrors());
    }

    @Test
    void getMyAdvs_authenticatedUser_returnsManagerAdverts() throws Exception {
        loginUser();
        List<Advert> adverts = List.of(new Advert(), new Advert());
        when(manager.getUserAdverts(MAIL)).thenReturn(adverts);

        assertEquals(adverts, service.getMyAdvs());
    }

    @Test
    void getMyAdvs_noSession_delegatesToManagerWithNullEmail() throws Exception {
        when(request.getSession(false)).thenReturn(null);
        service.getMyAdvs();

        verify(manager).getUserAdverts(null);
    }

    @Test
    void getMyAdvert_authenticatedUser_returnsOwnedAdvert() throws Exception {
        loginUser();

        Advert advert = new Advert();
        advert.setId("adv-1");

        when(manager.getMyAdvert("adv-1", MAIL)).thenReturn(advert);

        assertSame(advert, service.getMyAdvert("adv-1"));
        verify(manager).getMyAdvert("adv-1", MAIL);
    }

    @Test
    void getMyAdvert_noSession_delegatesWithNullEmail() throws Exception {
        when(request.getSession(false)).thenReturn(null);

        service.getMyAdvert("adv-1");

        verify(manager).getMyAdvert("adv-1", null);
    }

    @Test
    void getMyAdvert_unknownOrOtherUserAdvert_propagatesAdvException() throws Exception {
        loginUser();

        when(manager.getMyAdvert("adv-1", MAIL)).thenThrow(new AdvException(List.of(AdvError.ADVERT_NOT_AVAILABLE)));

        AdvException thrown = assertThrows(AdvException.class, () -> service.getMyAdvert("adv-1"));

        assertEquals(List.of(AdvError.ADVERT_NOT_AVAILABLE), thrown.getErrors());
    }

    @Test
    void updateAdvert_authenticatedUser_delegatesAndReturnsUpdatedAdvert() throws Exception {
        loginUser();

        Advert input = new Advert();
        Advert updated = new Advert();
        updated.setId("adv-1");

        when(manager.modify("adv-1", MAIL, input)).thenReturn(updated);

        assertSame(updated, service.updateAdvert("adv-1", input));
        verify(manager).modify("adv-1", MAIL, input);
    }

    @Test
    void updateAdvert_noSession_delegatesWithNullEmail() throws Exception {
        when(request.getSession(false)).thenReturn(null);

        Advert input = new Advert();
        service.updateAdvert("adv-1", input);

        verify(manager).modify("adv-1", null, input);
    }

    @Test
    void updateAdvert_invalidAdvert_propagatesAdvException() throws Exception {
        loginUser();

        Advert input = new Advert();

        when(manager.modify("adv-1", MAIL, input)).thenThrow(new AdvException(List.of(AdvError.TITLE_MISSING)));

        AdvException thrown = assertThrows(AdvException.class, () -> service.updateAdvert("adv-1", input));

        assertEquals(List.of(AdvError.TITLE_MISSING), thrown.getErrors());
    }

    @Test
    void updateAdvert_nullAdvert_propagatesInvalidAdvert() throws Exception {
        loginUser();

        when(manager.modify("adv-1", MAIL, null)).thenThrow(new AdvException(List.of(AdvError.INVALID_ADVERT)));

        AdvException thrown = assertThrows(AdvException.class, () -> service.updateAdvert("adv-1", null));

        assertEquals(List.of(AdvError.INVALID_ADVERT), thrown.getErrors());
    }
    @Test
    void removeAdvert_authenticatedUser_delegatesToManagerWithSessionEmail() throws Exception {
        loginUser();
        service.removeAdvert("advId");
        verify(manager).removeAdvert("advId", MAIL);
    }
    @Test
    void removeAdvert_noSession_delegatesToManagerWithNullEmail() throws Exception {
        when(request.getSession(false)).thenReturn(null);
        service.removeAdvert("advId");
        verify(manager).removeAdvert("advId", null);
    }
    @Test
    void removeAdvert_unknownOrOtherUserAdvert_propagatesAdvException() throws Exception {
        loginUser();
        doThrow(new AdvException(List.of(AdvError.ADVERT_NOT_AVAILABLE))).when(manager).removeAdvert("advId", MAIL);

        AdvException thrown = assertThrows(AdvException.class, () -> service.removeAdvert("advId"));

        assertEquals(List.of(AdvError.ADVERT_NOT_AVAILABLE), thrown.getErrors());
    }
    @Test
    void getOtherUsersAdverts_authenticatedUser_returnsManagerAdverts() throws Exception {
        loginUser();
        List<Advert> adverts = List.of(new Advert(), new Advert());
        when(manager.getOtherUsersAdverts(MAIL)).thenReturn(adverts);

        assertEquals(adverts, service.getOtherUsersAdverts());
    }
    @Test
    void getOtherUsersAdverts_noSession_delegatesToManagerWithNullEmail() throws Exception {
        when(request.getSession(false)).thenReturn(null);

        service.getOtherUsersAdverts();

        verify(manager).getOtherUsersAdverts(null);
    }
    @Test
    void getOtherUsersAdvert_authenticatedUser_returnsManagerAdvert() throws Exception {
        loginUser();
        Advert advert = new Advert();
        when(manager.getOtherUsersAdvert("adv-1", MAIL)).thenReturn(advert);

        assertSame(advert, service.getOtherUsersAdvert("adv-1"));
        verify(manager).getOtherUsersAdvert("adv-1", MAIL);
    }
    @Test
    void getOtherUsersAdvert_noSession_delegatesToManagerWithNullEmail() throws Exception {
        when(request.getSession(false)).thenReturn(null);
        service.getOtherUsersAdvert("adv-1");

        verify(manager).getOtherUsersAdvert("adv-1", null);
    }
    @Test
    void getOtherUsersAdvert_advertNotAvailable_propagatesAdvException() throws Exception {
        loginUser();
        when(manager.getOtherUsersAdvert("adv-1", MAIL)).thenThrow(new AdvException(List.of(AdvError.ADVERT_NOT_AVAILABLE)));
        AdvException thrown = assertThrows(AdvException.class, () -> service.getOtherUsersAdvert("adv-1"));

        assertEquals(List.of(AdvError.ADVERT_NOT_AVAILABLE), thrown.getErrors());
    }

    @Test
    void getAdvertsByAuthor_validUsername_returnsManagerAdverts() {
        loginUser();

        String username = "altroAutore";

        Advert first = new Advert();
        first.setAuthor(username);

        Advert second = new Advert();
        second.setAuthor(username);

        List<Advert> adverts = List.of(first, second);

        when(manager.retrieveAuthorsAdverts(username)).thenReturn(adverts);

        assertEquals(adverts, service.retrieveAuthorsAdverts(username));

        verify(manager).retrieveAuthorsAdverts(username);
    }

    @Test
    void getAdvertsByAuthor_authorWithoutAdverts_returnsEmptyList() {
        loginUser();

        String username = "altroAutore";

        when(manager.retrieveAuthorsAdverts(username)).thenReturn(List.of());

        List<Advert> result = service.retrieveAuthorsAdverts(username);

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(manager).retrieveAuthorsAdverts(username);
    }

}
