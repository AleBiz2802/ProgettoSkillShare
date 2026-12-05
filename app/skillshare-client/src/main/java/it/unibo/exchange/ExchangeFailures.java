package it.unibo.exchange;

import it.unibo.adv.AdvException;
import it.unibo.notice.ErrorMessages;

    /** Traduzione in messaggi per l'utente delle chiamate al server fallite, comune alle pagine della richiesta di scambio */
    public final class ExchangeFailures {
        private ExchangeFailures() {
    }

    /**
     * Sceglie il messaggio per una chiamata al server fallita.
     * @param caught l'errore della chiamata
     * @return il primo errore indicato dal server, se è una {@link ExchangeRequestException} o una
     * {@link AdvException}; altrimenti {@link ErrorMessages#GENERIC_ERROR}
     */
    public static String message(Throwable caught) {
        if (caught instanceof ExchangeRequestException exception && !exception.getErrors().isEmpty()) {
            return exception.getErrors().get(0).getMessage();
        }
        if (caught instanceof AdvException exception && !exception.getErrors().isEmpty()) {
            return exception.getErrors().get(0).getMessage();
        }
        return ErrorMessages.GENERIC_ERROR;
    }
}
