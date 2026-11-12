package it.unibo.profile;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.io.ByteArrayInputStream;
import java.io.PrintWriter;
import java.io.StringWriter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletContext;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class PhotoUploadServletTest {

    private static final String EMAIL = "prova@email.it";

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

    private ServletConfig servletConfig;
    private ServletContext servletContext;

    @BeforeEach
    void setUp() throws Exception {

        storage = mock(PhotoStorage.class);
        manager = mock(PersonalizationManager.class);
        userRepository = mock(UserAuthRepository.class);

        req = mock(HttpServletRequest.class);
        resp = mock(HttpServletResponse.class);
        session = mock(HttpSession.class);
        part = mock(Part.class);

        servletConfig = mock(ServletConfig.class);
        servletContext = mock(ServletContext.class);

        when(servletConfig.getServletContext()).thenReturn(servletContext);

        servlet = new PhotoUploadServlet(storage, manager, userRepository);

        servlet.init(servletConfig);

        loggedUser = new Utente(EMAIL);
        loggedUser.setFoto("old-photo.jpg");

        when(req.getSession(false)).thenReturn(session);

        when(session.getAttribute("user")).thenReturn(EMAIL);

        when(userRepository.getProfile(EMAIL)).thenReturn(loggedUser);

        when(req.getPart("foto")).thenReturn(part);

        when(part.getSize()).thenReturn(100L);

        when(part.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[]{1, 2, 3}));

        responseBody = new StringWriter();

        when(resp.getWriter()).thenReturn(new PrintWriter(responseBody));
    }

    @Test
    void upload_success_updatesProfile() throws Exception {

        String newName = "550e8400-e29b-41d4-a716-446655440000.jpg";

        when(storage.save(any())).thenReturn(newName);

        when(manager.setPhoto(EMAIL, newName)).thenReturn("old-photo.jpg");

        servlet.doPost(req, resp);

        verify(manager).setPhoto(EMAIL, newName);

        verify(storage).delete("old-photo.jpg");

        assertTrue(responseBody.toString().contains("UPLOAD_SUCCESS"));
    }

    @Test
    void upload_withoutAuthentication_returns401() throws Exception {

        when(req.getSession(false)).thenReturn(null);

        when(userRepository.getProfile(null)).thenReturn(null);

        servlet.doPost(req, resp);

        verify(resp).setStatus(HttpServletResponse.SC_UNAUTHORIZED);

        verifyNoInteractions(manager);
    }

    @Test
    void upload_withoutFile_returns400() throws Exception {

        when(req.getPart("foto")).thenReturn(null);

        servlet.doPost(req, resp);

        verify(resp).setStatus(HttpServletResponse.SC_BAD_REQUEST);

        verifyNoInteractions(manager);
    }

    @Test
    void upload_emptyFile_returns400() throws Exception {

        when(part.getSize()).thenReturn(0L);

        servlet.doPost(req, resp);

        verify(resp).setStatus(HttpServletResponse.SC_BAD_REQUEST);

        verifyNoInteractions(manager);
    }

    @Test
    
    void upload_invalidFile_returns400() throws Exception {

        when(storage.save(any())).thenThrow(new IllegalArgumentException(ProfileError.IMAGE_FORMAT.name() ));

        servlet.doPost(req, resp);

        verify(resp).setStatus(HttpServletResponse.SC_BAD_REQUEST);

        assertTrue(responseBody.toString().contains("IMAGE_FORMAT"));

        verifyNoInteractions(manager);

        verify(storage, never()).delete("old-photo.jpg");
    }


    @Test
    void upload_databaseFailure_deletesNewPhoto() throws Exception {

        String newName = "550e8400-e29b-41d4-a716-446655440000.jpg";

        when(storage.save(any())).thenReturn(newName);

        when(manager.setPhoto(EMAIL, newName)).thenThrow(new RuntimeException("Errore database"));

        servlet.doPost(req, resp);

        verify(resp).setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

        verify(storage).delete(newName);

        verify(storage, never()).delete("old-photo.jpg");
    }

    @Test
    void upload_notAuthenticatedFromManager_deletesNewPhoto() throws Exception {

        String newName = "550e8400-e29b-41d4-a716-446655440000.jpg";

        when(storage.save(any())).thenReturn(newName);

        when(manager.setPhoto(EMAIL, newName)).thenThrow(new AuthException(AuthError.NOT_AUTHENTICATED));

        servlet.doPost(req, resp);

        verify(resp).setStatus(HttpServletResponse.SC_UNAUTHORIZED);

        verify(storage).delete(newName);

        verify(storage, never()).delete("old-photo.jpg");
    }


    @Test
    void upload_imageTooLarge_returns413() throws Exception {

        when(part.getSize()).thenReturn(10L * 1024 * 1024 + 1);

        servlet.doPost(req, resp);

        verify(resp).setStatus(
            HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE
        );

        assertTrue(
            responseBody.toString().contains("IMAGE_TOO_LARGE")
        );

        verify(storage, never()).save(any());

        verifyNoInteractions(manager);

        verify(storage, never()).delete("old-photo.jpg");
    }


    @Test
    void upload_storageTooLarge_returns413() throws Exception {

        when(storage.save(any())).thenThrow(
            new IllegalArgumentException(
                ProfileError.IMAGE_TOO_LARGE.name()
            )
        );

        servlet.doPost(req, resp);

        verify(resp).setStatus(
            HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE
        );

        assertTrue(
            responseBody.toString().contains("IMAGE_TOO_LARGE")
        );

        verifyNoInteractions(manager);

        verify(storage, never()).delete("old-photo.jpg");
    }

}