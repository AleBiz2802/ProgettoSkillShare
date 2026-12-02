package it.unibo.exchange;

import com.google.gwt.dom.client.Element;
import com.google.gwt.dom.client.NodeList;
import com.google.gwt.event.logical.shared.ShowRangeHandler;
import com.google.gwt.event.logical.shared.ValueChangeHandler;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.datepicker.client.CalendarUtil;
import com.google.gwt.user.datepicker.client.DatePicker;
import it.unibo.adv.TimeSlot;

import java.util.*;

/**
 * Selettore della data di una lezione, per una fascia oraria.
 * <p>
 * Sono selezionabili solo i giorni che cadono nel giorno della settimana della fascia, <br> con la lezione non ancora
 * iniziata e non segnati come non disponibili con {@link #addUnavailableDates(Collection)}; gli altri sono
 * disabilitati. I giorni della fascia che non sono più selezionabili sono barrati.
 * </p>
 * <p>
 * Senza fascia ({@link #setSlot(TimeSlot)}) nessun giorno è selezionabile.
 * </p>
 * @implNote L'orologio è quello del browser: la verifica che conta è quella del server all'invio.
 * @implSpec {@link com.google.gwt.event.logical.shared.ValueChangeEvent} viene lanciato a ogni selezione dell'utente e
 * quando la data scelta non è più selezionabile.
 */
class LessonDatePicker extends Composite {
    // Classi di stile dei giorni nel DatePicker (tema Clean e exchange.css usano gli stessi nomi)
    private static final String DAY_STYLE = "datePickerDay";
    private static final String DISABLED_DAY_STYLE = "datePickerDayIsDisabled";
    /** Giorni in cui cercare la prossima lezione */
    private static final int SEARCH_DAYS = 8;

    private final DatePicker picker = new DatePicker();
    /** Date ISO segnalate come non disponibili, ad esempio perché occupate dall'insegnante */
    private final Set<String> unavailable = new HashSet<>();
    private TimeSlot slot;
    private boolean availabilityVerified;

    /** Costruisce un selettore senza fascia. */
    LessonDatePicker() {
        picker.addStyleName("exchange-date");
        picker.addShowRangeHandler(event -> refresh());
        initWidget(picker);
    }

    /** @return {@code true} se la lezione è già iniziata */
    @SuppressWarnings("deprecation")
    private static boolean hasStarted(Lesson lesson) {
        Date now = new Date();
        return lesson.hasStarted(LessonDates.toIso(now), now.getHours() * 60 + now.getMinutes());
    }

    /**
     * Indica se è stata verificata la disponibilità dell'insegnante per il periodo mostrato.
     */
    void setAvailabilityVerified(boolean verified) {
        availabilityVerified = verified;
        refresh();
    }

    /**
     * Cambia la fascia e mostra il mese della prossima lezione.
     */
    void setSlot(TimeSlot newSlot) {
        setSlot(newSlot, null);
    }

    /**
     * Cambia la fascia e mostra il mese della data indicata, se ancora localmente valida. Non seleziona automaticamente
     * la data.
     */
    void setSlot(TimeSlot newSlot, String preferredDate) {
        slot = newSlot;
        availabilityVerified = false;
        unavailable.clear();
        picker.setValue(null, false);

        Date preferred = LessonDates.fromIso(preferredDate);

        if (preferred != null && isSelectable(preferred)) {
            picker.setCurrentMonth(preferred);
        } else {
            picker.setCurrentMonth(nextLessonDay());
        }

        refresh();
    }

    /**
     * Seleziona una data ISO se disponibile.
     * @return true se la data è stata selezionata
     */
    boolean selectDate(String isoDate) {
        Date date = LessonDates.fromIso(isoDate);

        if (!availabilityVerified || date == null || !isSelectable(date)) {
            return false;
        }

        picker.setValue(date, true);

        return true;
    }

    /**
     * Verifica se una data ISO rispetta le condizioni di selezionabilità attualmente conosciute dal calendario.
     */
    boolean isDateSelectable(String isoDate) {
        Date date = LessonDates.fromIso(isoDate);

        return date != null && isSelectable(date);
    }

    /**
     * Segna delle date come non disponibili: la data scelta tra queste viene tolta.
     * @param isoDates le date nel formato ISO {@code YYYY-MM-DD}
     */
    void addUnavailableDates(Collection<String> isoDates) {
        if (unavailable.addAll(isoDates)) {
            refresh();
        }
    }

    /** @return la data scelta nel formato ISO {@code YYYY-MM-DD}, {@code null} se nessuna */
    String getLessonDate() {
        Date value = picker.getValue();
        return value == null ? null : LessonDates.toIso(value);
    }

    /**
     * @return la prima data mostrata dal calendario, comprese quelle dei mesi vicini, nel formato ISO; {@code null} se
     * non è ancora disegnato
     */
    String getFirstVisibleDate() {
        Date first = picker.getFirstDate();
        return first == null ? null : LessonDates.toIso(first);
    }

    /**
     * @return l'ultima data mostrata dal calendario, comprese quelle dei mesi vicini, nel formato ISO; {@code null} se
     * non è ancora disegnato
     */
    String getLastVisibleDate() {
        Date last = picker.getLastDate();
        return last == null ? null : LessonDates.toIso(last);
    }

    /** Registra un handler notificato quando l'utente sceglie una data o la data scelta non è più selezionabile. */
    HandlerRegistration addValueChangeHandler(ValueChangeHandler<Date> handler) {
        return picker.addValueChangeHandler(handler);
    }

    /** Registra un handler notificato quando cambiano le date mostrate, ad esempio al cambio di mese. */
    HandlerRegistration addShowRangeHandler(ShowRangeHandler<Date> handler) {
        return picker.addShowRangeHandler(handler);
    }

    /** Riapplica a ogni data mostrata se è selezionabile e toglie la data scelta se non lo è più. */
    private void refresh() {
        Date first = picker.getFirstDate();
        Date last = picker.getLastDate();
        if (first != null && last != null) {
            List<Date> all = new ArrayList<>();
            List<Date> enabled = new ArrayList<>();
            List<Date> disabled = new ArrayList<>();
            List<Date> unavailableDays = new ArrayList<>();
            Date day = CalendarUtil.copyDate(first);
            for (int i = CalendarUtil.getDaysBetween(first, last); i >= 0; i--) {
                Date copy = CalendarUtil.copyDate(day);
                all.add(copy);
                if (availabilityVerified && isSelectable(copy)) {
                    enabled.add(copy);
                } else {
                    disabled.add(copy);
                    if (isSlotDay(copy) && !isSelectable(copy)) {
                        unavailableDays.add(copy);
                    }
                }
                CalendarUtil.addDaysToDate(day, 1);
            }
            picker.setTransientEnabledOnDates(true, enabled);
            picker.setTransientEnabledOnDates(false, disabled);
            picker.removeStyleFromDates("exchange-date-unavailable", all);
            picker.addStyleToDates("exchange-date-unavailable", unavailableDays);
        }
        Date value = picker.getValue();
        if (value != null && !isSelectable(value)) {
            picker.setValue(null, true);
        }
        limitTabStopsToEnabledDays();
    }

    /**
     * Rende raggiungibili con {@code Tab} solo i giorni selezionabili.
     * <p>Il {@link DatePicker} lascia tra le tappe ogni giorno del mese, anche quelli disabilitati.</p>
     * @implNote Non c'è un'API per le celle: si lavora sul DOM, riconoscendole dalle classi di stile del
     * {@link DatePicker}. Va rifatto a ogni ridisegno del calendario, che reimposta le tappe.
     */
    private void limitTabStopsToEnabledDays() {
        NodeList<Element> cells = picker.getElement().getElementsByTagName("td");
        for (int i = 0; i < cells.getLength(); i++) {
            Element cell = cells.getItem(i);
            if (!cell.hasClassName(DAY_STYLE)) {
                continue;
            }
            boolean enabled = !cell.hasClassName(DISABLED_DAY_STYLE);
            cell.setTabIndex(enabled ? 0 : -1);
            cell.setAttribute("aria-disabled", String.valueOf(!enabled));
        }
    }

    /** @return il primo giorno, da oggi, in cui cade una lezione della fascia */
    private Date nextLessonDay() {
        Date day = new Date();
        for (int i = 0; i < SEARCH_DAYS; i++) {
            if (isSelectable(day)) {
                return day;
            }
            CalendarUtil.addDaysToDate(day, 1);
        }
        return new Date();
    }

    private boolean isSelectable(Date day) {
        Lesson lesson = lessonOn(day);
        return lesson != null && !unavailable.contains(lesson.getDate()) && !hasStarted(lesson);
    }

    /** @return {@code true} se il giorno è quello della settimana della fascia */
    private boolean isSlotDay(Date day) {
        return lessonOn(day) != null;
    }

    /** @return la lezione della fascia in quel giorno; {@code null} se non c'è una fascia o il giorno non corrisponde */
    private Lesson lessonOn(Date day) {
        return Lesson.parse(slot, LessonDates.toIso(day));
    }
}
