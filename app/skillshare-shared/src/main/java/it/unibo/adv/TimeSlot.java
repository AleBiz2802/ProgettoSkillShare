package it.unibo.adv;

import java.io.Serializable;
import java.util.Objects;

/** Modello della Fascia settimanale di disponibilità oraria
 * <p> Gli orari sono espressi in minuti dalla mezzanotte (da 0 a 1440, dove 1440 è la fine della giornata). </p>
 * Le regole di conformità della fascia sono definite in {@link AdvValidator}.
 */
public class TimeSlot implements Serializable {
    private Weekday day;
    private int startTime;
    private int endTime;

    @SuppressWarnings("unused")
    private TimeSlot() {}

    /** Costruisce una fascia oraria.
     *
     * @param day giorno della settimana
     * @param startTime orario di inizio
     * @param endTime orario di fine
     */
    public TimeSlot(Weekday day, int startTime, int endTime) {
        this.day = day;
        this.startTime = startTime;
        this.endTime = endTime;
    }

//    GETTER
    public Weekday getDay() { return day; }
    public int getStartTime() { return startTime; }
    public int getEndTime() { return endTime; }

    /** Durata della fascia.
     * @return i minuti tra inizio e fine, <br> negativi se la fine precede l'inizio
     */
    public int getDuration() {
        return endTime - startTime;
    }

    /** Verifica se la fascia è equivalente ad un oggetto generico.
     * <p> Due fasce sono equivalenti se hanno lo stesso giorno, lo stesso orario di inizio e lo stesso orario di fine. </p>
     * @param o oggetto generico da confrontare
     * @return <b>true</b> se l'oggetto è una fascia oraria equivalente, <b>false</b> altrimenti
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TimeSlot slot)) return false;
        return day == slot.day && startTime == slot.startTime && endTime == slot.endTime;
    }

    @Override
    public int hashCode() {
        return Objects.hash(day, startTime, endTime);
    }
}