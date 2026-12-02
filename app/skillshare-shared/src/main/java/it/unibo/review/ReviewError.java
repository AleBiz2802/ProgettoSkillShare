package it.unibo.review;

import it.unibo.error.ErrorWithMessage;

import static it.unibo.review.ReviewValidator.MAX_COMMENT_LENGTH;

/**
 * Motivi per cui una recensione non è valida.
 * Ogni valore contiene il messaggio da mostrare all'utente.
 */
public enum ReviewError implements ErrorWithMessage {

    INVALID_REVIEW("Dati della recensione mancanti o non validi"),
    INVALID_ADVERT("Annuncio non valido"),
    ADVERT_NOT_AVAILABLE("Annuncio non disponibile"),
    RATING_MISSING("La valutazione è obbligatoria"),
    INVALID_RATING("La valutazione deve essere compresa tra 0 e 10"),
    COMMENT_MISSING("Il commento è obbligatorio"),
    COMMENT_TOO_LONG("Il commento non può superare "+ MAX_COMMENT_LENGTH + " caratteri"),
    CREATION_DATE_MISSING("Data di creazione mancante"),
    INVALID_CREATION_DATE("La data di creazione non può essere futura");

    private final String message;

    ReviewError(String message) {
        this.message = message;
    }

    /** Restituisce il messaggio associato all'errore. */
    @Override
    public String getMessage() {
        return message;
    }
}