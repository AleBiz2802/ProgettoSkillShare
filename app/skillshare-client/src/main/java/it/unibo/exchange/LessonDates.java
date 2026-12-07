package it.unibo.exchange;

import com.google.gwt.i18n.client.DateTimeFormat;
import it.unibo.adv.TimeSlot;
import it.unibo.adv.calendar.TimeSlotCalendar;

import java.util.Date;

/** Conversione e descrizione per l'utente delle date delle lezioni */
public final class LessonDates {
    private static final DateTimeFormat ISO = DateTimeFormat.getFormat("yyyy-MM-dd");
    /** Formato del tipo: lunedì 7 dicembre 2026 */
    private static final DateTimeFormat LONG = DateTimeFormat.getFormat("EEEE d MMMM yyyy");

    private LessonDates() {
    }

    /** @return la data nel formato ISO {@code YYYY-MM-DD} */
    static String toIso(Date date) {
        return ISO.format(date);
    }

    /**
     * Converte una data ISO in una Date.
     * @return la data oppure null se non valida
     */
    static Date fromIso(String date) {
        if (date == null) {
            return null;
        }

        try {
            Date parsed = ISO.parseStrict(date);
            return date.equals(toIso(parsed)) ? parsed : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Formatta una lezione come testo per l'utente, ad esempio {@code lunedì 7 dicembre 2026, 15:00–18:00}.
     * @param lesson la lezione da formattare
     * @return data e orario della lezione
     * @implNote se la data non è leggibile resta nel formato ISO
     */
    public static String toText(Lesson lesson) {
        String date = lesson.getDate();
        try {
            date = LONG.format(ISO.parseStrict(date));
        } catch (IllegalArgumentException e) {
            // data non leggibile: resta quella ISO
        }
        TimeSlot slot = lesson.getSlot();
        return date + ", " + TimeSlotCalendar.formatTime(slot.getStartTime()) + "–" + TimeSlotCalendar.formatTime(slot.getEndTime());
    }

    /**
     * Calcola l'istante in cui finisce una lezione.
     * @param lesson la lezione
     * @return data e ora di fine della lezione, nel fuso orario del browser
     */
    @SuppressWarnings("deprecation")
    public static Date endOf(Lesson lesson) {
        Date day = ISO.parseStrict(lesson.getDate()); // Una Lesson ha sempre una data valida
        int end = lesson.getSlot().getEndTime();
        return new Date(day.getYear(), day.getMonth(), day.getDate(), end / 60, end % 60);
    }
}
