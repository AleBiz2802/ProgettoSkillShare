package it.unibo.profile;

/**Motivi per cui il server rifiuta una richiesta di autenticazione.
 *
 * <p>Ogni valore porta il messaggio da mostrare all'utente</p>
 */
public enum AuthError {

    EMAIL_ALREADY_USED("Email già utilizzata"),
    USERNAME_ALREADY_USED("Username già utilizzata"),
    INVALID_CREDENTIALS("Credenziali non valide"),
    NOT_AUTHENTICATED("Sessione scaduta o utente non autenticato"),
    INVALID_EMAIL("Formato email non valido"),
    INVALID_USERNAME("Formato username non valido"),
    INVALID_PASSWORD("La password non rispetta i requisiti richiesti");


    private final String message;

    AuthError(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
