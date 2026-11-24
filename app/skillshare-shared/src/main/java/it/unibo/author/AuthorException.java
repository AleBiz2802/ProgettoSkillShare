package it.unibo.author;

/**Eccezione relativa al rifiuto del caricamento del profilo dell'autore
 * <p>
 *     Porta l'elenco dei motivi di rifiuto come lista di {@link AuthorError}, in modo che l'utente sia informato di tutte le correzioni da apportare.
 * </p>
 */
public class AuthorException extends Exception{

    private AuthorError error;

    @SuppressWarnings("unused")
    private AuthorException() {}

    public AuthorException(AuthorError error) {
        super(error.getMessage());
        this.error = error;
    }

    public AuthorError getError() {
        return error;
    }
    
}
