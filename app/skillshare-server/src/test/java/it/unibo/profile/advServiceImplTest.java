package it.unibo.profile;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class advServiceImplTest {

    @Test
    void addNewAdv_delegaAlManager() throws Exception {
        advAdderManager manager = mock(advAdderManager.class);
        Annuncio atteso = mock(Annuncio.class);

        when(manager.addOnDb("Ripetizioni", "Matematica", "Lun 15-18",
                "Analisi", "a@b.it", 20.0f)).thenReturn(atteso);

        advServiceImpl service = new advServiceImpl(manager);

        Annuncio risultato = service.addNewAdv("Ripetizioni", "Matematica",
                "Lun 15-18", "Analisi", "a@b.it", 20.0f);

        assertSame(atteso, risultato);
        verify(manager).addOnDb("Ripetizioni", "Matematica", "Lun 15-18",
                "Analisi", "a@b.it", 20.0f);
    }

    @Test
    void addNewAdv_propagaAuthException() throws Exception {
        advAdderManager manager = mock(advAdderManager.class);
        when(manager.addOnDb(any(), any(), any(), any(), any(), anyFloat()))
                .thenThrow(new AuthException(AuthError.INVALID_CREDENTIALS));

        advServiceImpl service = new advServiceImpl(manager);

        assertThrows(AuthException.class, () ->
                service.addNewAdv("t", "d", "o", "c", "m", 1f));
    }
}