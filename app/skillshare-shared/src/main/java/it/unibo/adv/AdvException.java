package it.unibo.adv;

import it.unibo.error.MultipleErrorException;

import java.util.ArrayList;
import java.util.List;

/**Eccezione relativa al rifiuto di un annuncio
 * <p>
 *     Porta l'elenco dei motivi di rifiuto come lista di {@link AdvError}, in modo che l'utente sia informato di tutte le correzioni da apportare.
 * </p>
 */
public class AdvException extends MultipleErrorException {
    private ArrayList<AdvError> errors = new ArrayList<>();

    @SuppressWarnings("unused")
    private AdvException() {}

    public AdvException(List<AdvError> errors) {
        super(errors);
        this.errors = new ArrayList<>(errors);
    }

    @Override
    public List<AdvError> getErrors() {
        return errors;
    }
}
