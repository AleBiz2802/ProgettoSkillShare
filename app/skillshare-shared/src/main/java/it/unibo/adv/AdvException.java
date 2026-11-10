package it.unibo.adv;

import java.util.ArrayList;
import java.util.List;

/**Eccezione relativa al rifiuto di un annuncio
 * <p>
 *     Porta l'elenco dei motivi di rifiuto come lista di {@link AdvError}, in modo che l'utente sia informato di tutte le correzioni da apportare.
 * </p>
 */
public class AdvException extends Exception {
    private ArrayList<AdvError> errors = new ArrayList<>();

    @SuppressWarnings("unused")
    private AdvException() {}

    public AdvException(List<AdvError> errors) {
        super(buildMessage(errors));
        this.errors = new ArrayList<>(errors);
    }

    public List<AdvError> getErrors() {
        return errors;
    }

    private static String buildMessage(List<AdvError> errors) {
        StringBuilder message = new StringBuilder();
        for (AdvError error : errors) {
            if (!message.isEmpty()) message.append("; ");
            message.append(error.getMessage());
        }
        return message.toString();
    }
}
