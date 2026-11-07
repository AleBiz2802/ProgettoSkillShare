
package it.unibo.profile;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.io.ByteArrayInputStream;
import java.io.PrintWriter;
import java.io.StringWriter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

public class PhotoUploadServletTest {

    private PhotoStorage storage;
    private PersonalizationManager manager;
    private UserAuthRepository userRepository;
    private PhotoUploadServlet servlet;

    private HttpServletRequest req;
    private HttpServletResponse resp;
    private HttpSession session;
    private Part part;

    private Utente loggedUser;
    private StringWriter responseBody;

    @BeforeEach
    void setUp() throws Exception {

        // Mock delle dipendenze
        storage = mock(PhotoStorage.class);
        manager = mock(PersonalizationManager.class);
        userRepository = mock(UserAuthRepository.class);

        req = mock(HttpServletRequest.class);
        resp = mock(HttpServletResponse.class);
        session = mock(HttpSession.class);
        part = mock(Part.class);

        servlet = new PhotoUploadServlet(storage, manager, userRepository);
        loggedUser = new Utente("prova@email.it");
        loggedUser.setFoto("old-photo.jpg");

        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(loggedUser.getEmail());
        when(userRepository.getProfile(loggedUser.getEmail())).thenReturn(loggedUser);

        // Simula il file caricato
        when(req.getPart("foto")).thenReturn(part);
        when(part.getSize()).thenReturn(100L);
        when(part.getInputStream()).thenReturn(
            new ByteArrayInputStream(new byte[] {1, 2, 3})
        );
        // Simula la risposta HTTP
        responseBody = new StringWriter();

        when(resp.getWriter()).thenReturn(
            new PrintWriter(responseBody)
        );
    }

    @Test
    void upload_success_updatesProfile() throws Exception {

        // Arrange
        String newName =
            "550e8400-e29b-41d4-a716-446655440000.jpg";

        when(storage.save(any())).thenReturn(newName);
        when(manager.aggiornaUtente(
            eq(loggedUser), any(Utente.class)
        )).thenReturn(true);

        // Act
        servlet.doPost(req, resp);

        // Assert
        ArgumentCaptor<Utente> captor =
            ArgumentCaptor.forClass(Utente.class);

        verify(manager).aggiornaUtente(
            eq(loggedUser), captor.capture()
        );

        assertEquals(newName, captor.getValue().getFoto());

        verify(storage).delete("old-photo.jpg");

        assertTrue(responseBody.toString().contains("OK")
            || responseBody.toString().contains("UPLOAD_SUCCESS"));
    }

    @Test
    void upload_withoutAuthentication_returns401()
            throws Exception {

        // Arrange
        when(req.getSession(false)).thenReturn(null);

        // Act
        servlet.doPost(req, resp);

        // Assert
        verify(resp).setStatus(
            HttpServletResponse.SC_UNAUTHORIZED
        );

        verifyNoInteractions(storage, manager);
    }

    @Test
    void upload_withoutFile_returns400()
            throws Exception {

        when(req.getPart("foto")).thenReturn(null);

        servlet.doPost(req, resp);

        verify(resp).setStatus(
            HttpServletResponse.SC_BAD_REQUEST
        );

        verifyNoInteractions(storage, manager);
    }

    @Test
    void upload_emptyFile_returns400()
            throws Exception {

        when(part.getSize()).thenReturn(0L);

        servlet.doPost(req, resp);

        verify(resp).setStatus(
            HttpServletResponse.SC_BAD_REQUEST
        );

        verifyNoInteractions(storage, manager);
    }

    @Test
    void upload_invalidFile_returns400()
            throws Exception {

        when(storage.save(any())).thenThrow(
            new IllegalArgumentException(
                "Formato non supportato"
            )
        );

        servlet.doPost(req, resp);

        verify(resp).setStatus(
            HttpServletResponse.SC_BAD_REQUEST
        );

        verifyNoInteractions(manager);
    }

    @Test
    void upload_databaseFailure_deletesNewPhoto()
            throws Exception {

        String newName =
            "550e8400-e29b-41d4-a716-446655440000.jpg";

        when(storage.save(any())).thenReturn(newName);

        when(manager.aggiornaUtente(
            eq(loggedUser), any(Utente.class)
        )).thenReturn(false);

        servlet.doPost(req, resp);

        verify(resp).setStatus(
            HttpServletResponse.SC_INTERNAL_SERVER_ERROR
        );

        verify(storage).delete(newName);

        assertEquals("old-photo.jpg", loggedUser.getFoto());
    }
}
