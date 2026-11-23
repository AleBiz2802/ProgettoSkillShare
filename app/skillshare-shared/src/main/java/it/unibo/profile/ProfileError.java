package it.unibo.profile;

/**
 * Motivi per cui il server rifiuta una modifica del profilo.
 * <p>Ogni valore porta il messaggio da mostrare all'utente</p>
 */
public enum ProfileError {
    BIO_TOO_LONG("La biografia non può superare " + ProfileValidator.MAX_BIO_LENGTH + " caratteri."),
    DUPLICATE_TAGS("Non puoi inserire due tag equivalenti."),
    IMAGE_FORMAT("Formato immagine non supportato."),
    IMAGE_TOO_LARGE("L'immagine supera la dimensione massima consentita.");

    private final String message;

    ProfileError(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
