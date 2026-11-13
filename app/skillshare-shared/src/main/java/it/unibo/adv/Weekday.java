package it.unibo.adv;

/**
 * Giorni della settimana in cui può cadere una fascia di disponibilità ({@link TimeSlot}).
 * <p>Formati del giorno:</p>
 * <ul>
 *     <li>nome intero: {@code Lunedì};</li>
 *     <li>abbreviazione: {@code Lun};</li>
 *     <li>iniziale: {@code L} (TUESDAY=WEDNESDAY)</li>
 * </ul>
 */
public enum Weekday {
    MONDAY("Lunedì", "Lun", "L"),
    TUESDAY("Martedì", "Mar", "M"),
    WEDNESDAY("Mercoledì", "Mer", "M"),
    THURSDAY("Giovedì", "Gio", "G"),
    FRIDAY("Venerdì", "Ven", "V"),
    SATURDAY("Sabato", "Sab", "S"),
    SUNDAY("Domenica", "Dom", "D");

    private final String fullName;
    private final String shortName;
    private final String initial;

    Weekday(String fullName, String shortName, String initial) {
        this.fullName = fullName;
        this.shortName = shortName;
        this.initial = initial;
    }

    /** @return il nome intero: {@code Lunedì} */
    public String getFullName() {
        return fullName;
    }

    /** @return abbreviazione di 3 lettere {@code Lun} */
    public String getShortName() {
        return shortName;
    }

    /** @return l'iniziale: {@code L} */
    public String getInitial() {
        return initial;
    }
}
