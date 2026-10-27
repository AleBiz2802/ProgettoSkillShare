package it.unibo.profile;

/**Motivi per cui il server rifiuta una richiesta di autenticazione.
 *
 * <p>Ogni valore porta il messaggio da mostrare all'utente</p>
 */
public enum AuthError {

    EMAIL_ALREADY_USED("Email già utilizzata"),
    USERNAME_ALREADY_USED("Username già utilizzata"),
    INVALID_USERNAME("Username non valido"),
    INVALID_CREDENTIALS("Credenziali non valide");


    private final String message;

    AuthError(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
