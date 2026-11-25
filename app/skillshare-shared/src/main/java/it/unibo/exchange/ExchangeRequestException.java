package it.unibo.exchange;

import it.unibo.error.MultipleErrorException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Eccezione generata quando una richiesta di scambio non può essere completata.
 * <p>
 * Porta l'elenco dei motivi come lista di {@link ExchangeRequestError}: <br> gli errori di validazione sono riportati
 * tutti insieme, in modo che l'utente sia informato di tutte le correzioni da apportare.
 * </p>
 */
public class ExchangeRequestException extends MultipleErrorException {
    private ArrayList<ExchangeRequestError> errors = new ArrayList<>();

    /** Costruttore necessario per la serializzazione GWT-RPC. */
    public ExchangeRequestException() {
    }

    public ExchangeRequestException(List<ExchangeRequestError> errors) {
        super(errors);
        this.errors = new ArrayList<>(errors);
    }

    public ExchangeRequestException(ExchangeRequestError error) {
        this(Collections.singletonList(error));
    }

    @Override
    public List<ExchangeRequestError> getErrors() {
        return errors;
    }
}
