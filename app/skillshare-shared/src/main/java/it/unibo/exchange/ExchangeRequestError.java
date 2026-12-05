package it.unibo.exchange;

import it.unibo.error.ErrorWithMessage;

/** Errori relativi alle richieste di scambio. */
public enum ExchangeRequestError implements ErrorWithMessage {
    INVALID_REQUEST("La richiesta contiene dati mancanti o non validi"),
    TIME_SLOT_MISSING("Selezionare una fascia oraria"),
    INVALID_LESSON_DATE("Indicare una data valida, che cada nel giorno della fascia oraria selezionata"),
    INTEREST_SKILLS_MISSING("Indica almeno una competenza di interesse"),
    MESSAGE_MISSING("Il messaggio è obbligatorio"),
    ADVERT_NOT_AVAILABLE("L'annuncio non è disponibile."),
    TIME_SLOT_NOT_AVAILABLE("La fascia oraria selezionata non è più disponibile"),
    INTEREST_SKILL_NOT_AVAILABLE("Una competenza di interesse non è più insegnata nell'annuncio"),
    NO_COMPATIBLE_SKILLS("Non possiedi competenze compatibili con la controprestazione dell'annuncio"),
    LESSON_ALREADY_STARTED("La lezione è già iniziata"),
    DATE_OCCUPIED("L'insegnante ha già uno scambio accettato in quella data e fascia oraria"),
    OPEN_REQUEST_EXISTS("Esiste già una richiesta aperta per questo annuncio"),
    REQUEST_REJECTED("La richiesta per questo annuncio è stata rifiutata: non puoi inviarne altre"),
    REQUEST_NOT_AVAILABLE("La richiesta non è disponibile"),
    REQUEST_NOT_EDITABLE("La richiesta non è modificabile nello stato attuale"),
    REQUEST_INVALIDATED("La richiesta va corretta dallo studente"),
    TEACHER_BUSY("La richiesta si sovrappone a un tuo scambio accettato"),
    STUDENT_BUSY("La richiesta si sovrappone a uno scambio accettato dello studente");

    private final String message;

    ExchangeRequestError(String message) {
        this.message = message;
    }

    /**
     * Restituisce l'errore con cui una richiesta impedisce allo <i>studente</i> di inviarne un'altra per lo stesso
     * annuncio.
     * @param blocking la richiesta, rifiutata o aperta, dello studente
     * @return {@link #REQUEST_REJECTED} se è rifiutata, {@link #OPEN_REQUEST_EXISTS} altrimenti
     */
    public static ExchangeRequestError blockedBy(ExchangeRequest blocking) {
        return blocking.getStatus() == ExchangeRequestStatus.REJECTED ? REQUEST_REJECTED : OPEN_REQUEST_EXISTS;
    }

    @Override
    public String getMessage() {
        return message;
    }
}
