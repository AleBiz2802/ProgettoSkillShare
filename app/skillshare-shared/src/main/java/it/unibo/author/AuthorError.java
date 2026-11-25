package it.unibo.author;

/**Motivi per cui un profilo non si carica.
 *
 * <p>Ogni valore porta il messaggio da mostrare all'utente</p>
 */
public enum AuthorError {

    AUTHOR_NOT_FOUND("Il profilo dell'autore richiesto non esiste o non è disponibile.");

    private final String message;

    AuthorError(String message){
        this.message = message;
    }

    /** Restituisce il messaggio associato all'errore
     * @return il messaggio da mostrare all'utente
     */
    public String getMessage() {
        return message;
    }

    
}
