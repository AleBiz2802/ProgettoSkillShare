package it.unibo.booking;

import java.util.Date;

import it.unibo.adv.Weekday;
import it.unibo.exchange.Lesson;

/** Rappresenta una settimana del calendario delle prenotazioni. */
@SuppressWarnings("deprecation")
public class CalendarWeek {

    private final Date monday;

    public CalendarWeek(Date date) {
        this.monday = new Date(date.getTime());

        Weekday weekday = Lesson.weekdayOf(toIsoDate(monday));

        addDays(monday, - weekday.ordinal());
    }

    /** Sposta la data del numero di giorni indicato. */
    private static void addDays(Date date, int days) {
        date.setDate(date.getDate() + days);
    }

    /** Restituisce la data nel formato ISO. */
    private static String toIsoDate(Date date) {
        return (date.getYear() + 1900)+ "-" + pad(date.getMonth() + 1)+ "-" + pad(date.getDate());
    }

    private static String pad(int value) {
        return (value < 10 ? "0" : "") + value;
    }

    public Date getMonday() {
        return new Date(monday.getTime());
    }

    public Date getDate(Weekday day) {
        Date date = getMonday();
        addDays(date, day.ordinal());
        return date;
    }

    public Date getSunday() {
        return getDate(Weekday.SUNDAY);
    }

    public void previousWeek() {
        addDays(monday, -7);
    }

    public void nextWeek() {
        addDays(monday, 7);
    }

    public boolean contains(String date) {
        if (Lesson.weekdayOf(date) == null) {
            return false;
        }

        return date.compareTo(toIsoDate(getMonday())) >= 0 && date.compareTo(toIsoDate(getSunday())) <= 0;
    }
}