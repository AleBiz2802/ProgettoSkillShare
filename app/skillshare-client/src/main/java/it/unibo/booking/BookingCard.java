package it.unibo.booking;

import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.logical.shared.HasSelectionHandlers;
import com.google.gwt.event.logical.shared.SelectionEvent;
import com.google.gwt.event.logical.shared.SelectionHandler;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;

import it.unibo.App;
import it.unibo.chat.ChatGUI;
import it.unibo.exchange.Lesson;
import it.unibo.exchange.LessonDates;
import it.unibo.routing.Route;

public class BookingCard extends Composite implements HasSelectionHandlers<Booking> {
    static {
        StyleInjector.inject(BookingResources.INSTANCE.css().getText());
    }

    private final FlowPanel card = new FlowPanel();

    /** Apre la chat associata alla prenotazione. */
    private void openChat(Booking booking) {
        App.navigate(Route.CHAT, ChatGUI.parameter(booking.getCounterpartyUsername(), booking.getAdvertId()));
    }

    public BookingCard(Booking booking) {
        card.setStyleName("booking-card");
        Label title = new Label(booking.getAdvertTitle());
        title.setStyleName("booking-card-title");
        FlowPanel heading = new FlowPanel();
        heading.setStyleName("booking-card-heading");
        heading.add(title);
        Label status = new Label(booking.getStatus().getLabel());
        status.setStyleName("booking-card-status");
        status.addStyleName(booking.getStatus() == BookingStatus.ACCEPTED ? "booking-accepted" : "booking-completed");
        heading.add(status);

        card.add(heading);
        Label counterparty = new Label("Utente: " + booking.getCounterpartyUsername());
        card.add(counterparty);
        Label role = new Label("Ruolo: " + booking.getRole().getLabel());
        card.add(role);
        Lesson lesson = Lesson.parse(booking.getTimeSlot(), booking.getLessonDate());

        FlowPanel lessonRow = new FlowPanel();
        lessonRow.setStyleName("booking-lesson-row");

        if (lesson != null) {
            Label lessonLabel = new Label("Lezione: " + LessonDates.toText(lesson));
            lessonRow.add(lessonLabel);
        } else {
            lessonRow.add(new Label("Data e orario non disponibili"));
        }

        Button chatButton = new Button("Apri chat");
        chatButton.setStyleName("btn");
        chatButton.addStyleName("booking-chat-button");
        chatButton.addClickHandler(event -> {
            event.stopPropagation();
            openChat(booking);
        });

        lessonRow.add(chatButton);
        card.add(lessonRow);
        initWidget(card);
        card.addDomHandler(event -> SelectionEvent.fire(this, booking), ClickEvent.getType());
    }

    @Override
    public HandlerRegistration addSelectionHandler(SelectionHandler<Booking> handler) {
        return addHandler(handler, SelectionEvent.getType());
    }
}
