package it.unibo.adv.calendar;

import com.google.gwt.event.dom.client.HasMouseDownHandlers;
import com.google.gwt.event.dom.client.MouseDownEvent;
import com.google.gwt.event.dom.client.MouseDownHandler;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;

/**
 * Colonna di un giorno di {@link TimeSlotCalendar}.
 * <p> Il primo figlio è lo sfondo con le righe orarie, gli altri sono le fasce. </p>
 * <p> Accetta {@link MouseDownHandler}: {@link TimeSlotEditor} vi registra la creazione delle fasce. </p>
 * Il costruttore e i metodi di modifica sono {@code package-private}: li usa solo {@link TimeSlotCalendar}.
 */
class DayColumn extends FlowPanel implements HasMouseDownHandlers {
    private final FlowPanel hourRows = new FlowPanel();

    DayColumn() {
        setStyleName("tsc-day");
        hourRows.setStyleName("tsc-lines"); // disattiva l'evento del puntatore
        add(hourRows);
    }

    /** Riempie lo sfondo con le celle orarie */
    void fillHourRows(int hours, String height) {
        hourRows.clear();
        for (int i = 0; i < hours; i++) {
            Label cell = new Label();
            cell.setStyleName("tsc-hour-cell");
            cell.setHeight(height);
            hourRows.add(cell);
        }
    }

    /** Toglie le fasce, lasciando lo sfondo */
    void clearSlots() {
        while (getWidgetCount() > 1)
            remove(1);
    }

    @Override
    public HandlerRegistration addMouseDownHandler(MouseDownHandler handler) {
        return addDomHandler(handler, MouseDownEvent.getType());
    }
}
