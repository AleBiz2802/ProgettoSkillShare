package it.unibo.exchange;

import java.io.Serializable;

/**
 * Rappresenta una modifica confermata di una richiesta di scambio,
 * conservando il momento della modifica e i valori precedenti e aggiornati.
 */
public final class ExchangeRequestModification implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Istante della modifica espresso in millisecondi dall'Unix Epoch. */
    private final long modificationDate;
    private final ExchangeRequestSnapshot previousValues;
    private final ExchangeRequestSnapshot updatedValues;

    public ExchangeRequestModification(
            long modificationDate,
            ExchangeRequestSnapshot previousValues,
            ExchangeRequestSnapshot updatedValues) {

        this.modificationDate = modificationDate;
        this.previousValues = previousValues;
        this.updatedValues = updatedValues;
    }

    public long getModificationDate() {
        return modificationDate;
    }

    public ExchangeRequestSnapshot getPreviousValues() {
        return previousValues;
    }

    public ExchangeRequestSnapshot getUpdatedValues() {
        return updatedValues;
    }
}