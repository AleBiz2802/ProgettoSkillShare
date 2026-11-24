package it.unibo.exchange;

/**
 * Errori relativi alle richieste di scambio.
 */
public enum ExchangeRequestError {

    INVALID_REQUEST("La richiesta contiene dati mancanti o non validi."),

    ADVERT_NOT_AVAILABLE("L'annuncio non è disponibile."),

    TIME_SLOT_NOT_AVAILABLE("La fascia oraria selezionata non è più disponibile.");

    private final String message;

    ExchangeRequestError(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}