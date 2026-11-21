package it.unibo.skill;

import static it.unibo.skill.TagValidator.MIN_LETTERS;

/**Motivi per cui il server rifiuta l'inserimento del tag.
 *
 * <p>Ogni valore porta il messaggio da mostrare all'utente</p>
 */
public enum TagError {

    TOO_SHORT("Il tag deve contenere almeno "+ MIN_LETTERS +" lettere"),
    INVALID_CHARACTERS("Il nome contiene dei caratteri non permessi"),
    USED_IN_ANNOUNCEMENT("Il tag e' attualmente utilizzato in un annuncio ");

    private final String message;

    TagError(String message) {
        this.message = message;
    }

    /** Restituisce il messaggio proposto associato all'errore
     *
     * @return il messaggio hardcoded
     */
    public String getMessage() {
        return message;
    }
}

