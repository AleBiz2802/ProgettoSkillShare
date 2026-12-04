package it.unibo.booking;

import java.io.Serializable;

import it.unibo.adv.TimeSlot;

/** Rappresenta uno scambio dell'utente autenticato. */
public class Booking implements Serializable {

    private String requestId;
    private String advertId;
    private String advertTitle;
    private String counterpartyUsername;
    private String lessonDate;
    private TimeSlot timeSlot;
    private BookingRole role;
    private BookingStatus status;

    public Booking() {}

    public Booking(String requestId,String advertId,String advertTitle,String counterpartyUsername,String lessonDate,TimeSlot timeSlot,BookingRole role,BookingStatus status){

        this.requestId = requestId;
        this.advertId = advertId;
        this.advertTitle = advertTitle;
        this.counterpartyUsername = counterpartyUsername;
        this.lessonDate = lessonDate;
        this.timeSlot = timeSlot;
        this.role = role;
        this.status = status;
    }
    // GETTER
    public String getRequestId() {
        return requestId;
    }

    public String getAdvertId() {
        return advertId;
    }

    public String getAdvertTitle() {
        return advertTitle;
    }

    public String getCounterpartyUsername() {
        return counterpartyUsername;
    }

    public String getLessonDate() {
        return lessonDate;
    }

    public TimeSlot getTimeSlot() {
        return timeSlot;
    }

    public BookingRole getRole() {
        return role;
    }

    public BookingStatus getStatus() {
        return status;
    }
}