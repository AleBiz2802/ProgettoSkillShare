package it.unibo.booking;

/** Rappresenta il ruolo dell'utente nella prenotazione. */
public enum BookingRole {

    STUDENT("Studente"),
    TEACHER("Insegnante");

    private final String label;

    BookingRole(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}