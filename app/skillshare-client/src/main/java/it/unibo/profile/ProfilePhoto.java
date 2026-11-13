package it.unibo.profile;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.ui.Image;

/**
 * Foto profilo dell'utente connesso, con segnaposto se manca o non si carica.
 * @implNote la foto è servita da {@code PhotoUploadServlet} (GET) e riguarda solo l'utente connesso
 */
public class ProfilePhoto extends Image {

    private static final int SIZE = 80;

    public ProfilePhoto() {
        String placeholder = GWT.getHostPageBaseURL() + "images/profile-picture-default.jpg";

        setUrl(placeholder);
        setPixelSize(SIZE, SIZE);

        addErrorHandler(event -> {
            if (!placeholder.equals(getUrl())) {
                setUrl(placeholder);
            }
        });
    }

    /**
     * Mostra la foto dell'utente, o il segnaposto se non ne ha una.
     * @param user utente connesso
     */
    public void show(Utente user) {
        if (user.getFoto() != null && !user.getFoto().isBlank()) {
            setUrl(GWT.getModuleBaseURL() + "upload-photo");
        }
    }
}
