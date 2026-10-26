
package it.unibo.profile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.nio.file.Files;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;

/** Si occupa di trasformare il file della foto caricato dall'utente e lo spedisce al db attraverso {@link PersonalizationManager} */
public class PhotoUploadServlet extends HttpServlet {

    private static final String SESSION_USER_KEY = "user";
    static final String FIELD_NAME = "foto";

    private final PhotoStorage storage;
    private final PersonalizationManager personalizationManager;

    public PhotoUploadServlet() {
        this(
            new PhotoStorage(PhotoStorage.defaultDir()),
            new PersonalizationManager(
                new PersonalizationExecutor(
                    new UserAuthRepository()
                )
            )
        );
    }

    PhotoUploadServlet(
        PhotoStorage storage,
        PersonalizationManager personalizationManager
    ) {
        this.storage = storage;
        this.personalizationManager = personalizationManager;
    }

    /**
     * Riceve la foto caricata dall'utente, la salva sul server
     * e aggiorna il riferimento alla foto nel database.
     * Restituisce un messaggio che indica il successo
     * o il fallimento dell'operazione.
    */
    @Override
    protected void doPost( HttpServletRequest req, HttpServletResponse resp ) throws IOException, ServletException {

        resp.setContentType("text/html;charset=UTF-8");

        HttpSession session = req.getSession(false);

        Utente loggedUser = session == null? null: (Utente) session.getAttribute(SESSION_USER_KEY);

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

        String oldPhoto = loggedUser.getFoto();

        Utente update = new Utente();
        update.setFoto(newName);

        boolean success;

        try {
            success = personalizationManager.aggiornaUtente(
                loggedUser, update
            );
        } catch (RuntimeException e) {
            getServletContext().log( "Errore aggiornamento profilo", e);
            success = false;
        }

        if (!success) {
            storage.delete(newName);

            resp.setStatus(
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write( "ERROR: salvataggio non riuscito");
            return;
        }

        loggedUser.setFoto(newName);

        if (oldPhoto != null && !oldPhoto.equals(newName)) {
            storage.delete(oldPhoto);
        }

        resp.getWriter().write("UPLOAD_SUCCESS");
    }

    /**
     * Recupera la foto profilo dell'utente autenticato tramite {@link PhotoStorage}.
     * Se la foto esiste, la invia al client HTTP con il Content-Type appropriato,
     * permettendone la visualizzazione nella GUI.
     * In caso contrario, restituisce un codice di errore HTTP.
     */
    @Override
    protected void doGet(
            HttpServletRequest req,
            HttpServletResponse resp
    ) throws IOException, ServletException {

        // Recupera la sessione
        HttpSession session = req.getSession(false);

        Utente loggedUser = session == null
            ? null
            : (Utente) session.getAttribute(SESSION_USER_KEY);

        // Verifica autenticazione
        if (loggedUser == null) {
            resp.sendError(
                HttpServletResponse.SC_UNAUTHORIZED
            );
            return;
        }

        // Recupera il nome della foto
        String photoName = loggedUser.getFoto();

        if (photoName == null || photoName.trim().isEmpty()) {
            resp.sendError(
                HttpServletResponse.SC_NOT_FOUND
            );
            return;
        }

        // Trova il file tramite PhotoStorage
        Path photoPath = storage.resolve(photoName);

        if (photoPath == null) {
            resp.sendError(
                HttpServletResponse.SC_NOT_FOUND
            );
            return;
        }

        // Imposta il tipo di immagine
        resp.setContentType(
            PhotoStorage.contentTypeOf(photoName)
        );

        // Evita di memorizzare in cache foto private
        resp.setHeader("Cache-Control", "no-store");
        resp.setHeader("X-Content-Type-Options", "nosniff");

        // Invia l'immagine al browser
        Files.copy(photoPath, resp.getOutputStream());
    }

}
