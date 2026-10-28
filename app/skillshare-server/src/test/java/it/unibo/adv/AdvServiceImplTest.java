package it.unibo.adv;

import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdvServiceImplTest {

    @Test
    void addNewAdv_delegaAlManager() throws Exception {
        AdvAdderManager manager = mock(AdvAdderManager.class);
        Advert atteso = mock(Advert.class);

        when(manager.addOnDb("Ripetizioni", "Matematica", "Lun 15-18",
                "Analisi", "a@b.it", 20.0f)).thenReturn(atteso);

        AdvServiceImpl service = new AdvServiceImpl(manager);

        Advert risultato = service.addNewAdv("Ripetizioni", "Matematica",
                "Lun 15-18", "Analisi", "a@b.it", 20.0f);

        assertSame(atteso, risultato);
        verify(manager).addOnDb("Ripetizioni", "Matematica", "Lun 15-18",
                "Analisi", "a@b.it", 20.0f);
    }

    @Test
    void addNewAdv_propagaAuthException() throws Exception {
        AdvAdderManager manager = mock(AdvAdderManager.class);
        when(manager.addOnDb(any(), any(), any(), any(), any(), anyFloat()))
                .thenThrow(new AuthException(AuthError.INVALID_CREDENTIALS));

        AdvServiceImpl service = new AdvServiceImpl(manager);

        assertThrows(AuthException.class, () ->
                service.addNewAdv("t", "d", "o", "c", "m", 1f));
    }
}