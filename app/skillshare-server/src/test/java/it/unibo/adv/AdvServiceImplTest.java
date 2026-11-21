package it.unibo.adv;

import com.google.gwt.user.server.rpc.jakarta.AbstractRemoteServiceServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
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
    void removeAdvert_validId_delegatesToManager() {
        service.removeAdvert("advId");

        verify(manager).removeAdvert("advId");
    }
    @Test
    void removeAdvert_managerThrows_propagatesException() {
        doThrow(new IllegalArgumentException()).when(manager).removeAdvert(null);

        assertThrows(IllegalArgumentException.class, () -> service.removeAdvert(null));
    }
}
