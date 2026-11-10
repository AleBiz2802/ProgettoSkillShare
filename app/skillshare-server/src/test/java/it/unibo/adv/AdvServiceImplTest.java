package it.unibo.adv;

import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdvServiceImplTest {
    private static final String MAIL = "a@b.it";

    @Test
    void publish_validRequest_delegatesToManager() throws Exception {
        AdvManager manager = mock(AdvManager.class);
        Advert toPublish = new Advert();
        Advert saved = new Advert();
        when(manager.publish(toPublish, MAIL)).thenReturn(saved);

        AdvServiceImpl service = new AdvServiceImpl(manager);

        assertSame(saved, service.publish(toPublish, MAIL));
        verify(manager).publish(toPublish, MAIL);
    }

    @Test
    void publish_unknownUser_propagatesAuthException() throws Exception {
        AdvManager manager = mock(AdvManager.class);
        when(manager.publish(any(), any()))
                .thenThrow(new AuthException(AuthError.NOT_AUTHENTICATED));

        AdvServiceImpl service = new AdvServiceImpl(manager);

        assertThrows(AuthException.class, () ->
                service.publish(new Advert(), "m"));
    }

    @Test
    void publish_nonCompliantAdvert_propagatesAdvException() throws Exception {
        AdvManager manager = mock(AdvManager.class);
        when(manager.publish(any(), any()))
                .thenThrow(new AdvException(List.of(AdvError.TITLE_MISSING)));

        AdvServiceImpl service = new AdvServiceImpl(manager);

        AdvException thrown = assertThrows(AdvException.class, () ->
                service.publish(new Advert(), MAIL));
        assertEquals(List.of(AdvError.TITLE_MISSING), thrown.getErrors());
    }
}
