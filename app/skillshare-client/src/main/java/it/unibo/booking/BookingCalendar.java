package it.unibo.booking;

import java.util.ArrayList;
import java.util.List;
import java.util.Date;

import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.logical.shared.HasSelectionHandlers;
import com.google.gwt.event.logical.shared.SelectionEvent;
import com.google.gwt.event.logical.shared.SelectionHandler;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.i18n.client.DateTimeFormat;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;

import it.unibo.adv.TimeSlot;
import it.unibo.adv.Weekday;
import it.unibo.adv.calendar.TimeSlotCalendar;

public class BookingCalendar extends TimeSlotCalendar implements HasSelectionHandlers<Booking>  {

    private List<Booking> allBookings = new ArrayList<>();

    private List<Booking> weekBookings = new ArrayList<>();

    private CalendarWeek week = new CalendarWeek(new Date());

    public BookingCalendar() {
        super();
        updateDayHeadings();
    }
    /** Restituisce il mese e l'anno della settimana visualizzata. */
    public String getMonthLabel() {

        DateTimeFormat formatter = DateTimeFormat.getFormat("MMMM yyyy");
        String firstMonth = formatter.format(week.getMonday());
        String lastMonth = formatter.format(week.getSunday());

    return firstMonth.equals(lastMonth)? firstMonth: firstMonth + " – " + lastMonth;
       
    }

    private void updateDayHeadings() {

        DateTimeFormat format = DateTimeFormat.getFormat("dd/MM");

        for (Weekday day : Weekday.values()) {

            Date date = week.getDate(day);

            setDayHeading(day, format.format(date));
        }
    }

    @Override
    protected void decorateBlock(FlowPanel block,Label body,int index,TimeSlot slot) {
        Booking booking = weekBookings.get(index);
        String timeRange = body.getText();

        body.setText(timeRange);

        Label lessonTitle = new Label(booking.getAdvertTitle());
        lessonTitle.setStyleName("booking-calendar-title");

        Label counterparty = new Label(booking.getCounterpartyUsername());
        counterparty.setStyleName("booking-calendar-user");

        block.add(lessonTitle);
        block.add(counterparty);

        block.addStyleName("booking-calendar-event");

        block.addStyleName(booking.getRole() == BookingRole.STUDENT? "booking-calendar-student": "booking-calendar-teacher");
        block.setTitle(booking.getAdvertTitle() + "\n"+ booking.getCounterpartyUsername() + "\n"+ booking.getRole().getLabel() + "\n"+ timeRange);

        block.addDomHandler(event -> SelectionEvent.fire(this, booking),ClickEvent.getType());

    }


    public void previousWeek() {
        week.previousWeek();
        refreshCalendar();
    }

    public void nextWeek() {
        week.nextWeek();
        refreshCalendar();
    }

    /** Seleziona le prenotazioni della settimana visualizzata */
    private void updateWeekBookings() {
        weekBookings.clear();
        for (Booking booking : allBookings){
            if(week.contains(booking.getLessonDate())){
                weekBookings.add(booking);
            }
        }
    }

    /** Visualizza gli appuntamenti della settimana corrente. */
    private void renderWeekBookings() {

        List<TimeSlot> slots = new ArrayList<>();

        for (Booking booking : weekBookings) {
            slots.add(booking.getTimeSlot());
        }

        setValue(slots);
    }

    /** Aggiorna il calendario della settimana visualizzata. */
    private void refreshCalendar() {
        updateDayHeadings();
        updateWeekBookings();
        renderWeekBookings();
    }

    /** Imposta le prenotazioni da visualizzare nel calendario. */
    public void setBookings(List<Booking> bookings) {
        allBookings = new ArrayList<>(bookings);
        refreshCalendar();
    }

    public String getWeekLabel() {
        DateTimeFormat format = DateTimeFormat.getFormat("dd/MM/yyyy");

        return format.format(week.getMonday())+ " – "+ format.format(week.getSunday());
    }

    /** Visualizza la settimana contenente la data indicata. */
    public void showWeek(String date) {

        DateTimeFormat format = DateTimeFormat.getFormat("yyyy-MM-dd");

        week = new CalendarWeek(format.parseStrict(date));

        refreshCalendar();
    }

   @Override
    public HandlerRegistration addSelectionHandler(
            SelectionHandler<Booking> handler) {

        return addHandler(handler, SelectionEvent.getType());
    }
}