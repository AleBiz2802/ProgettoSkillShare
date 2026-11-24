package it.unibo.exchange;

/**
 * Eccezione generata quando una richiesta di scambio
 * non può essere completata.
 */
public class ExchangeRequestException extends Exception {

    private ExchangeRequestError error;

    /**
     * Costruttore necessario per la serializzazione GWT-RPC.
     */
    public ExchangeRequestException() {
    }

    public ExchangeRequestException(ExchangeRequestError error) {
        super(error.getMessage());
        this.error = error;
    }

    public ExchangeRequestError getError() {
        return error;
    }
}