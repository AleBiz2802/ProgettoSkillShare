package it.unibo;

/**
 * Motivi per cui il server rifiuta una richiesta di autenticazione.
 *
 * Ogni valore porta il messaggio da mostrare all'utente
 */
public enum AuthError {

    EMAIL_ALREADY_USED("Email già utilizzata"),
    INVALID_CREDENTIALS("Credenziali non valide");

    private final String message;

    AuthError(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
