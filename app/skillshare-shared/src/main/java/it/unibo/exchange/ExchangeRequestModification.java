package it.unibo.exchange;

import java.io.Serializable;

/**
 * Rappresenta una modifica confermata di una richiesta di scambio, conservando il momento della modifica e i valori
 * precedenti e aggiornati.
 */
public final class ExchangeRequestModification implements Serializable {

    private static final long serialVersionUID = 1L;

    private long modificationDate;
    private ExchangeRequestSnapshot previousValues;
    private ExchangeRequestSnapshot updatedValues;

    /** Costruttore necessario per la serializzazione GWT-RPC. */
    private ExchangeRequestModification() {
    }

    public ExchangeRequestModification(long modificationDate, ExchangeRequestSnapshot previousValues, ExchangeRequestSnapshot updatedValues) {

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