package it.unibo.adv;

import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdvServiceImplTest {

    @Test
    void addNewAdv_validRequest_delegatesToManager() throws Exception {
        AdvAdderManager manager = mock(AdvAdderManager.class);
        Advert toPublish = new Advert();
        Advert saved = new Advert();
        when(manager.addOnDb(toPublish, "a@b.it")).thenReturn(saved);

        AdvServiceImpl service = new AdvServiceImpl(manager);

        assertSame(saved, service.addNewAdv(toPublish, "a@b.it"));
        verify(manager).addOnDb(toPublish, "a@b.it");
    }

    @Test
    void addNewAdv_unknownUser_propagatesAuthException() throws Exception {
        AdvAdderManager manager = mock(AdvAdderManager.class);
        when(manager.addOnDb(any(), any()))
                .thenThrow(new AuthException(AuthError.INVALID_CREDENTIALS));

        AdvServiceImpl service = new AdvServiceImpl(manager);

        assertThrows(AuthException.class, () ->
                service.addNewAdv(new Advert(), "m"));
    }

    @Test
    void addNewAdv_nonCompliantAdvert_propagatesAdvException() throws Exception {
        AdvAdderManager manager = mock(AdvAdderManager.class);
        when(manager.addOnDb(any(), any()))
                .thenThrow(new AdvException(List.of(AdvError.TITLE_MISSING)));

        AdvServiceImpl service = new AdvServiceImpl(manager);

        AdvException thrown = assertThrows(AdvException.class, () ->
                service.addNewAdv(new Advert(), "m"));
        assertEquals(List.of(AdvError.TITLE_MISSING), thrown.getErrors());
    }
}
