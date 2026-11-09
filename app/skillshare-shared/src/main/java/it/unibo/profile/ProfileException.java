package it.unibo.profile;



/**
 * Eccezzione lanciata quando il server rifiuta
 * una modifica al profilo.
 * <p>Il motivo è un valore di {@link ProfileError}</p>
 *
 * @implNote la classe prevede la serializzazione di GWT
 */
public class ProfileException extends Exception {

    private ProfileError error;

    @SuppressWarnings("unused")
    private ProfileException() {

    }

    public ProfileException(ProfileError error) {
        super(error.name());
        this.error = error;
    }

    public ProfileError getError() {
        return error;
    }
}
