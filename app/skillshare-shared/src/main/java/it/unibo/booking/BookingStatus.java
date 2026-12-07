package it.unibo.booking;

/** Rappresenta lo stato di uno scambio. */
public enum BookingStatus {

    ACCEPTED("Accettato"),
    COMPLETED("Concluso");

    private final String label;

    BookingStatus(String label) {
        this.label = label;
    }

    /** Restituisce lo stato da visualizzare all'utente. */
    public String getLabel() {
        return label;
    }
}