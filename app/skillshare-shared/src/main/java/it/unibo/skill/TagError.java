package it.unibo.skill;

/**Motivi per cui il server rifiuta l'insermineto del tag.
 *
 * <p>Ogni valore porta il messaggio da mostrare all'utente</p>
 */
public enum TagError {

    TOO_SHORT("Il tag deve contenere almeno 3 caratteri"),
    INVALID_CHARACTERS("Il nome contiene dei caratteri non permessi.");

    private final String message;

    TagError(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}

