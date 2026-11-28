package it.unibo.exchange;

import it.unibo.adv.TimeSlot;
import it.unibo.adv.Weekday;

import java.util.Date;
import java.util.Objects;

/**
 * Lesson è una fascia oraria ({@link TimeSlot}) in una data precisa.
 * <p> È sempre valida: la data esiste, è nel formato ISO {@code YYYY-MM-DD} e cade nel giorno della settimana della
 * fascia. </p>
 * <p>
 * Una lezione si ottiene solo con {@link #parse(TimeSlot, String)}, che restituisce {@code null} per fascia e data che
 * non ne identificano una: chi raccoglie dati non ancora controllati, come {@link ExchangeRequest}, conserva fascia e
 * data separate.
 * </p>
 * <p>
 * L'orologio non è usato direttamente: {@link #hasStarted(String, int)} e {@link #hasEnded(String, int)} ricevono
 * l'istante, così client e server li usano con il proprio orologio. Non usa {@code java.time}, che in GWT non c'è.
 * </p>
 * <p>Una lezione non attraversa la mezzanotte, perché le fasce stanno dentro la giornata.</p>
 */
public final class Lesson {
    /** Giorni della settimana indicizzati a partire dalla domenica, come li restituisce {@link Date#getDay()} */
    private static final Weekday[] FROM_SUNDAY = {Weekday.SUNDAY, Weekday.MONDAY, Weekday.TUESDAY, Weekday.WEDNESDAY, Weekday.THURSDAY, Weekday.FRIDAY, Weekday.SATURDAY};
    /**
     * Primo anno accettato per la data della lezione.
     * <p>Prima del 1582 {@link Date} usa sulla JVM il calendario giuliano, che non concorda con quello gregoriano di
     * {@code java.time} usato dal server.</p>
     */
    private static final int MIN_YEAR = 1900;
    private final TimeSlot slot;
    /** Data nel formato ISO {@code YYYY-MM-DD}: l'ordine alfabetico è quello cronologico */
    private final String date;

    private Lesson(TimeSlot slot, String date) {
        this.slot = slot;
        this.date = date;
    }

    /**
     * Costruisce la lezione di una fascia in una data.
     * @param slot la fascia oraria
     * @param date la data nel formato ISO YYYY-MM-DD
     * @return la lezione, o <br> {@code null} se la fascia o il suo giorno mancano, la data non esiste o non è nel
     * formato, oppure non cade nel giorno della settimana della fascia
     */
    public static Lesson parse(TimeSlot slot, String date) {
        if (slot == null || slot.getDay() == null || weekdayOf(date) != slot.getDay()) {
            return null;
        }
        return new Lesson(slot, date);
    }

    /**
     * Calcola il giorno della settimana di una data, senza {@code java.time} che non è disponibile in GWT.
     * @param date la data nel formato ISO YYYY-MM-DD, con anno a partire da {@value #MIN_YEAR}
     * @return il giorno della settimana, o <br> {@code null} se la data è {@code null}, non è nel formato o non esiste
     */
    @SuppressWarnings("deprecation")
    public static Weekday weekdayOf(String date) {
        if (!isIsoFormat(date)) {
            return null;
        }
        int year = Integer.parseInt(date.substring(0, 4));  // YYYY -
        int month = Integer.parseInt(date.substring(5, 7)); // MM   -
        int day = Integer.parseInt(date.substring(8, 10));  // DD
        if (year < MIN_YEAR) {
            return null;
        }
        Date parsed = new Date(year - 1900, month - 1, day);
        // Il costruttore sposta le date inesistenti (30 febbraio, mese 13...) sul mese successivo
        if (parsed.getMonth() != month - 1 || parsed.getDate() != day) {
            return null;
        }
        return FROM_SUNDAY[parsed.getDay()];
    }

    /**
     * Controlla se la data è conforme al formato ISO 8601 (YYYY-MM-DD)
     * @param date la data da controllare
     * @return {@code true} se la data è conforme, {@code false} altrimenti
     */
    public static boolean isIsoFormat(String date) {
        if (date == null || date.length() != 10 || date.charAt(4) != '-' || date.charAt(7) != '-') {
            return false;
        }
        for (int i = 0; i < date.length(); i++) {
            if (i != 4 && i != 7 && (date.charAt(i) < '0' || date.charAt(i) > '9')) {
                return false;
            }
        }
        return true;
    }

    /** @return la fascia oraria della lezione */
    public TimeSlot getSlot() {
        return slot;
    }

    /** @return la data della lezione nel formato ISO YYYY-MM-DD */
    public String getDate() {
        return date;
    }

    /** @return il giorno della settimana della lezione, quello della fascia */
    public Weekday getWeekday() {
        return slot.getDay();
    }

    /**
     * Verifica se la lezione si sovrappone a un'altra.
     * <p> Le lezioni si sovrappongono se sono nella stessa data e i loro orari si intersecano; la fine è esclusa. </p>
     * @param other l'altra lezione, non {@code null}
     * @return {@code true} se si sovrappongono
     */
    public boolean overlaps(Lesson other) {
        return date.equals(other.date) && slot.getStartTime() < other.slot.getEndTime() && other.slot.getStartTime() < slot.getEndTime();
    }

    /**
     * Verifica se la lezione è già iniziata.
     * @param today     la data di oggi nel formato ISO YYYY-MM-DD
     * @param minuteNow l'ora attuale, in minuti dalla mezzanotte
     * @return {@code true} se la lezione inizia prima di adesso o in questo istante
     */
    public boolean hasStarted(String today, int minuteNow) {
        int comparison = date.compareTo(today);
        return comparison < 0 || (comparison == 0 && slot.getStartTime() <= minuteNow);
    }

    /**
     * Verifica se la lezione è già finita.
     * @param today     la data di oggi nel formato ISO YYYY-MM-DD
     * @param minuteNow l'ora attuale, in minuti dalla mezzanotte
     * @return {@code true} se la lezione finisce prima di adesso o in questo istante
     */
    public boolean hasEnded(String today, int minuteNow) {
        int comparison = date.compareTo(today);
        return comparison < 0 || (comparison == 0 && slot.getEndTime() <= minuteNow);
    }

    /** Due lezioni sono uguali se hanno la stessa fascia e la stessa data. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Lesson lesson)) {
            return false;
        }
        return slot.equals(lesson.slot) && date.equals(lesson.date);
    }

    @Override
    public int hashCode() {
        return Objects.hash(slot, date);
    }

    @Override
    public String toString() {
        return date + " " + slot.getDay() + " " + slot.getStartTime() + "-" + slot.getEndTime();
    }
}
