package it.unibo.exchange;

import java.io.Serializable;
import java.util.Date;

/** Aggiornamento di una richiesta di scambio */
public final class ExchangeRequestUpdate implements Serializable {
    private static final long serialVersionUID = 7L;
    private static final String COMPLIANT_TEXT = ": di nuovo conforme ai requisiti";

    private Date at;
    private UpdateReason reason;

    private ExchangeRequestUpdate() {}

    /**
     * @param at     l'istante dell'aggiornamento
     * @param reason il motivo dell'aggiornamento
     */
    public ExchangeRequestUpdate(Date at, UpdateReason reason) {
        this.at = at;
        this.reason = reason;
    }

    public Date getAt() {
        return at;
    }

    public UpdateReason getReason() {
        return reason;
    }

    /** @return il responsabile dell'aggiornamento, quello del suo motivo */
    public UpdateAuthor getAuthor() {
        return reason.getAuthor();
    }

    /** @return lo stato della richiesta dopo l'aggiornamento, quello del suo motivo */
    public ExchangeRequestStatus getStatus() {
        return reason.getStatus();
    }

    /**
     * Descrive l'aggiornamento.
     * @param previous l'aggiornamento precedente della richiesta, {@code null} se questo è il primo
     * @return la descrizione dell'aggiornamento basata sul motivo;
     */
    public String describe(ExchangeRequestUpdate previous) {
        if (reason == UpdateReason.MODIFIED && previous != null && previous.getStatus() == ExchangeRequestStatus.INVALIDATED) {
            return reason.getLabel() + COMPLIANT_TEXT;
        }
        return reason.getLabel();
    }
}
