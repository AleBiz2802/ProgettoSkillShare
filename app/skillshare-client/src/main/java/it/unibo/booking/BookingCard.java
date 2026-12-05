package it.unibo.booking;

import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;

import it.unibo.exchange.Lesson;
import it.unibo.exchange.LessonDates;

public class BookingCard extends Composite{
    static {
        StyleInjector.inject(BookingResources.INSTANCE.css().getText());
    }

     private final FlowPanel card = new FlowPanel();


     public BookingCard(Booking booking){
        card.setStyleName("booking-card");
        Label title = new Label(booking.getAdvertTitle());
        title.setStyleName("booking-card-title");
        FlowPanel heading = new FlowPanel();
        heading.setStyleName("booking-card-heading");
        heading.add(title);
        Label status = new Label(booking.getStatus().getLabel());
        status.setStyleName("booking-card-status");
        status.addStyleName(booking.getStatus() == BookingStatus.ACCEPTED? "booking-accepted": "booking-completed");
        heading.add(status);

        card.add(heading);
        Label counterparty = new Label("Utente: " + booking.getCounterpartyUsername());
        card.add(counterparty);
        Label role = new Label("Ruolo: " + booking.getRole().getLabel());
        card.add(role);
       Lesson lesson = Lesson.parse(booking.getTimeSlot(),booking.getLessonDate());

        if (lesson != null) {
            Label lessonLabel = new Label("Lezione: " + LessonDates.toText(lesson));
            card.add(lessonLabel);
        }
        else {
            card.add(new Label("Data e orario non disponibili"));
        }

        Button chatButton = new Button("Apri chat");
        chatButton.setStyleName("btn");
        chatButton.addStyleName("booking-chat-button");
        chatButton.setEnabled(false);

        card.add(chatButton);
        

        initWidget(card);

     }
    
}
