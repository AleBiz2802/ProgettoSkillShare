package it.unibo.profile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import it.unibo.skill.TagRepository;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

/**
 * Si occupa del caricamento della foto profilo
 * e dell'aggiornamento del relativo riferimento nel database.
 */
public class PhotoUploadServlet extends HttpServlet {

    private static final String FIELD_NAME = "foto";

    private final PhotoStorage storage;
    private final PersonalizationManager personalizationManager;
    private final UserAuthRepository userRepository;

    public PhotoUploadServlet() {
        this(
                new PhotoStorage(PhotoStorage.defaultDir()),
                new UserAuthRepository()
        );
    }

    private PhotoUploadServlet(
            PhotoStorage storage,
            UserAuthRepository userRepository) {

        this(
                storage,
                new PersonalizationManager(
                        userRepository,
                        new TagRepository()
                ),
                userRepository
        );
    }

    PhotoUploadServlet(
            PhotoStorage storage,
            PersonalizationManager personalizationManager,
            UserAuthRepository userRepository) {

        this.storage = storage;
        this.personalizationManager = personalizationManager;
        this.userRepository = userRepository;
    }

    /**
     * Riceve la foto caricata dall'utente, la salva sul server
     * e aggiorna il riferimento alla foto nel database.
     */
    @Override
    protected void doPost(
            HttpServletRequest req,
            HttpServletResponse resp) throws IOException {

        resp.setContentType("text/html;charset=UTF-8");

        String email = UserSession.getEmail(req);

        Utente loggedUser = userRepository.getProfile(email);

        if (loggedUser == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().write("ERROR: non autenticato");
            return;
        }

        Part part;

        try {
            part = req.getPart(FIELD_NAME);

        } catch (IllegalStateException | ServletException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("ERROR: upload non valido");
            return;
        }

        if (part == null || part.getSize() == 0) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("ERROR: nessun file");
            return;
        }

        String newName;

        try (InputStream in = part.getInputStream()) {
            newName = storage.save(in);

        } catch (IllegalArgumentException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("ERROR: file non valido");
            return;

        } catch (IOException e) {
            getServletContext().log("Errore upload foto", e);

            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write("ERROR: impossibile salvare la foto");
            return;
        }

        String oldPhoto;

        try {
            oldPhoto = personalizationManager.setPhoto(email, newName);

        } catch (AuthException e) {
            storage.delete(newName);

            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().write("ERROR: non autenticato");
            return;

        } catch (RuntimeException e) {
            storage.delete(newName);

            getServletContext().log(
                    "Errore aggiornamento profilo",
                    e
            );

            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write("ERROR: salvataggio non riuscito");
            return;
        }

        if (oldPhoto != null && !oldPhoto.equals(newName)) {
            storage.delete(oldPhoto);
        }

        resp.getWriter().write("UPLOAD_SUCCESS");
    }

    /**
     * Recupera la foto profilo dell'utente autenticato tramite
     * {@link PhotoStorage}.
     * Se la foto esiste, la invia al client.
     */
    @Override
    protected void doGet(
            HttpServletRequest req,
            HttpServletResponse resp) throws IOException {

        String email = UserSession.getEmail(req);

        Utente loggedUser = userRepository.getProfile(email);

        if (loggedUser == null) {
            resp.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String photoName = loggedUser.getFoto();

        if (photoName == null || photoName.trim().isEmpty()) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        Path photoPath = storage.resolve(photoName);

        if (photoPath == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        resp.setContentType(
                PhotoStorage.contentTypeOf(photoName)
        );

        resp.setHeader("Cache-Control", "no-store");
        resp.setHeader("X-Content-Type-Options", "nosniff");

        Files.copy(
                photoPath,
                resp.getOutputStream()
        );
    }
}