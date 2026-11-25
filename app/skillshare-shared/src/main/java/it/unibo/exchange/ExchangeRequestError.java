package it.unibo.exchange;

/** Errori relativi alle richieste di scambio. */
public enum ExchangeRequestError {
    INVALID_REQUEST("La richiesta contiene dati mancanti o non validi."),
    ADVERT_NOT_AVAILABLE("L'annuncio non è disponibile."),
    TIME_SLOT_NOT_AVAILABLE("La fascia oraria selezionata non è più disponibile."),
    INTEREST_SKILL_NOT_AVAILABLE("Una competenza di interesse non è più insegnata nell'annuncio."),
    NO_COMPATIBLE_SKILLS("Non possiedi competenze compatibili con la controprestazione dell'annuncio."),
    LESSON_ALREADY_STARTED("La lezione è già iniziata."),
    DATE_OCCUPIED("L'insegnante ha già uno scambio accettato in quella data e fascia oraria."),
    OPEN_REQUEST_EXISTS("Esiste già una richiesta aperta per questo annuncio."),
    REQUEST_REJECTED("La richiesta per questo annuncio è stata rifiutata: non puoi inviarne altre.");

    private final String message;

    ExchangeRequestError(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
