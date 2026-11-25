package it.unibo.exchange;

public enum ExchangeRequestStatus {
    /** Richiesta in ATTESA*/
    WAITING,
    /** Richiesta INVALIDATA */
    INVALIDATED,
    /** Richiesta ACCETTATA */
    ACCEPTED,
    /** Richiesta RIFIUTATA (acc: respinta) */
    REJECTED,
    /** Richiesta RITIRATA */
    RETREATED,
    /** Richiesta ANNULLATA */
    CANCELLED
}
// Una richiesta è APERTA se è in attesa, invalidata o accettata con lo scambio non ancora concluso.