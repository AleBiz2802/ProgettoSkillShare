package it.unibo.profile;

/**Eccezione lanciata quando il server rifiuta una richiesta di autenticazione
 * per un motivo che l'utente può correggere.
 * <p>Il motivo è un valore di {@link AuthError}</p>
 * @implNote la classe prevede la <i>serializzazione</i> di GWT: <br>
 * i campi non sono final, esiste il costruttore vuoto {@link AuthException#AuthException()}
 */
public class AuthException extends Exception {
    private AuthError error;

    @SuppressWarnings("unused")
    private AuthException() {
    }
    public AuthException(AuthError error) {
        super(error.getMessage());
        this.error = error;
    }

    public AuthError getError() {
        return error;
    }
}