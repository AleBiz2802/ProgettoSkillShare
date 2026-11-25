package it.unibo.error;

import java.util.List;

/**
 * Eccezione che porta l'elenco di tutti i motivi per cui un'operazione è stata rifiutata, <br>
 * in modo che l'utente sia informato di tutte le correzioni da apportare.
 * <p> Il messaggio dell'eccezione unisce i messaggi degli errori, separati da {@code "; "}. </p>
 * <p>
 * Non è generica perché Java non ammette eccezioni generiche: ogni sottoclasse conserva gli errori nel proprio enum e
 * ridefinisce {@link #getErrors()} con quel tipo.
 * </p>
 */
public abstract class MultipleErrorException extends Exception {
    protected static final String SEPARATOR = "; ";

    /** Costruttore necessario per la serializzazione GWT-RPC. */
    protected MultipleErrorException() {
    }

    /**
     * @param errors gli errori riscontrati, non {@code null}
     */
    protected MultipleErrorException(List<? extends ErrorWithMessage> errors) {
        super(buildMessage(errors));
    }

    /** @return gli errori riscontrati, nell'ordine in cui sono stati indicati */
    public abstract List<? extends ErrorWithMessage> getErrors();

    private static String buildMessage(List<? extends ErrorWithMessage> errors) {
        StringBuilder message = new StringBuilder();
        for (ErrorWithMessage error : errors) {
            if (!message.isEmpty()) {
                message.append(SEPARATOR);
            }
            message.append(error.getMessage());
        }
        return message.toString();
    }
}
