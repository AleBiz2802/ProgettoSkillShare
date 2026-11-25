package it.unibo.profile;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;



public class PhotoUploadServletTest {
    private static final String EMAIL = "prova@email.it";

    private PhotoStorage storage;
    private PersonalizationManager manager;
    private UserRepository userRepository;
    private PhotoUploadServlet servlet;

    private HttpServletRequest req;
    private HttpServletResponse resp;
	private Part part;

	private StringWriter responseBody;

    private static final String USERNAME = "anotherUser";
    private static final String AUTHOR_EMAIL = "author@email.it";
    private static final String AUTHOR_PHOTO = "author-photo.png";

    @TempDir
    Path tempDir;

    private User createRequestedUser(String photoName) {
        User user = new User(AUTHOR_EMAIL);
        user.setPhoto(photoName);

        when(req.getParameter("username")).thenReturn(USERNAME);
        when(userRepository.findByUsername(USERNAME)).thenReturn(user);

        return user;
    }

    private ByteArrayOutputStream mockPhotoResponse() throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        when(resp.getOutputStream()).thenReturn(
            new ServletOutputStream() {

                @Override
                public void write(int b) {
                    output.write(b);
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setWriteListener(WriteListener listener) {
                }
            }
        );

        return output;
    }

	@BeforeEach
    void setUp() throws Exception {
        storage = mock(PhotoStorage.class);
        manager = mock(PersonalizationManager.class);
        userRepository = mock(UserRepository.class);

        req = mock(HttpServletRequest.class);
        resp = mock(HttpServletResponse.class);
		HttpSession session = mock(HttpSession.class);
        part = mock(Part.class);
		ServletConfig servletConfig = mock(ServletConfig.class);
		ServletContext servletContext = mock(ServletContext.class);

        when(servletConfig.getServletContext()).thenReturn(servletContext);

        servlet = new PhotoUploadServlet(storage, manager, userRepository);
        servlet.init(servletConfig);

		User loggedUser = new User(EMAIL);
        loggedUser.setPhoto("old-photo.jpg");

        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(EMAIL);
        when(userRepository.getProfile(EMAIL)).thenReturn(loggedUser);
        when(req.getPart("photo")).thenReturn(part);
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

        when(req.getPart("photo")).thenReturn(null);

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

    @Test
    void get_withUsername_returnsRequestedUserPhoto() throws Exception {

        createRequestedUser(AUTHOR_PHOTO);

        byte[] photoBytes = {1, 2, 3};

        Path photoPath = tempDir.resolve(AUTHOR_PHOTO);
        Files.write(photoPath, photoBytes);

        when(storage.resolve(AUTHOR_PHOTO)).thenReturn(photoPath);

        ByteArrayOutputStream output = mockPhotoResponse();

        servlet.doGet(req, resp);

        verify(userRepository).findByUsername(USERNAME);

        verify(storage).resolve(AUTHOR_PHOTO);

        verify(storage, never()).resolve("old-photo.jpg");

        verify(resp).setContentType("image/png");

        verify(resp).setHeader("Cache-Control", "no-store");
        verify(resp).setHeader("X-Content-Type-Options", "nosniff");

        assertArrayEquals(photoBytes, output.toByteArray());

        verifyNoInteractions(manager);
    }

    @Test
    void get_withoutUsername_returnsLoggedUserPhoto() throws Exception {

        when(req.getParameter("username")).thenReturn(null);

        byte[] photoBytes = {4, 5, 6};

        Path photoPath = tempDir.resolve("old-photo.jpg");
        Files.write(photoPath, photoBytes);

        when(storage.resolve("old-photo.jpg")).thenReturn(photoPath);

        ByteArrayOutputStream output = mockPhotoResponse();

        servlet.doGet(req, resp);

        verify(userRepository, never()).findByUsername(any());

        verify(storage).resolve("old-photo.jpg");

        verify(resp).setContentType("image/jpeg");

        assertArrayEquals(photoBytes, output.toByteArray());
    }

    @Test
    void get_emptyUsername_returns400() throws Exception {

        when(req.getParameter("username")).thenReturn("");

        servlet.doGet(req, resp);

        verify(resp).sendError(HttpServletResponse.SC_BAD_REQUEST);

        verify(userRepository, never()).findByUsername(any());

        verifyNoInteractions(storage);
    }

    @Test
    void get_blankUsername_returns400() throws Exception {

        when(req.getParameter("username")).thenReturn("   ");

        servlet.doGet(req, resp);

        verify(resp).sendError(HttpServletResponse.SC_BAD_REQUEST);

        verify(userRepository, never()).findByUsername(any());

        verifyNoInteractions(storage);
    }

    @Test
    void get_unknownUsername_returns404() throws Exception {

        when(req.getParameter("username")).thenReturn(USERNAME);

        when(userRepository.findByUsername(USERNAME)).thenReturn(null);

        servlet.doGet(req, resp);

        verify(userRepository).findByUsername(USERNAME);

        verify(resp).sendError(HttpServletResponse.SC_NOT_FOUND);

        verifyNoInteractions(storage);
    }

    @Test
    void get_requestedUserWithoutPhoto_returns404() throws Exception {

        createRequestedUser(null);

        servlet.doGet(req, resp);

        verify(userRepository).findByUsername(USERNAME);

        verify(resp).sendError(HttpServletResponse.SC_NOT_FOUND);

        verifyNoInteractions(storage);
    }

    @Test
    void get_requestedUserPhotoMissing_returns404() throws Exception {

        createRequestedUser(AUTHOR_PHOTO);

        when(storage.resolve(AUTHOR_PHOTO)).thenReturn(null);

        servlet.doGet(req, resp);

        verify(storage).resolve(AUTHOR_PHOTO);

        verify(resp).sendError(HttpServletResponse.SC_NOT_FOUND);

        verify(resp, never()).getOutputStream();
    }

    @Test
    void get_withUsernameWithoutAuthentication_returns401() throws Exception {

        when(req.getSession(false)).thenReturn(null);

        when(userRepository.getProfile(null)).thenReturn(null);

        when(req.getParameter("username")).thenReturn(USERNAME);

        servlet.doGet(req, resp);

        verify(resp).setStatus(HttpServletResponse.SC_UNAUTHORIZED);

        assertTrue(
            responseBody.toString().contains("NOT_AUTHENTICATED")
        );

        verify(userRepository, never()).findByUsername(any());

        verifyNoInteractions(storage);
    }

    @Test
    void get_loggedUserWithoutPhoto_returnsRequestedUserPhoto()
            throws Exception {

        User loggedUser = new User(EMAIL);

        when(userRepository.getProfile(EMAIL)).thenReturn(loggedUser);

        createRequestedUser(AUTHOR_PHOTO);

        byte[] photoBytes = {1, 2, 3};

        Path photoPath = tempDir.resolve(AUTHOR_PHOTO);
        Files.write(photoPath, photoBytes);

        when(storage.resolve(AUTHOR_PHOTO)).thenReturn(photoPath);

        ByteArrayOutputStream output = mockPhotoResponse();

        servlet.doGet(req, resp);

        verify(userRepository).findByUsername(USERNAME);

        verify(storage).resolve(AUTHOR_PHOTO);

        assertArrayEquals(photoBytes, output.toByteArray());

        verify(resp, never()).sendError(anyInt());
    }

}