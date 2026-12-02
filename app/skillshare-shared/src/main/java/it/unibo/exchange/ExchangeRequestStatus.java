package it.unibo.exchange;

public enum ExchangeRequestStatus {
    /** Richiesta in ATTESA*/
    WAITING("in attesa"),
    /** Richiesta INVALIDATA */
    INVALIDATED("invalidata"),
    /** Richiesta ACCETTATA */
    ACCEPTED("accettata"),
    /** Richiesta RIFIUTATA (acc: respinta) */
    REJECTED("rifiutata"),
    /** Richiesta RITIRATA */
    RETREATED("ritirata"),
    /** Richiesta ANNULLATA */
    CANCELLED("annullata");

    private final String label;

    ExchangeRequestStatus(String label) {
        this.label = label;
    }

    /** @return il nome dello stato da mostrare all'utente, ad esempio {@code in attesa} */
    public String getLabel() {
        return label;
    }

    /**
     * Gli stati modificabili sono {@link #WAITING} e {@link #INVALIDATED}.
     * @return {@code true} se lo stato consente la modifica della richiesta
     */
    public boolean isEditable() {
        return this == WAITING || this == INVALIDATED;
    }
}
// Una richiesta è APERTA se è in attesa, invalidata o accettata con lo scambio non ancora concluso.
