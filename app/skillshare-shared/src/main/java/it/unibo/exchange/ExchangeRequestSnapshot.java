package it.unibo.exchange;

import it.unibo.adv.TimeSlot;
import it.unibo.skill.Tag;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Fotografia dei campi modificabili di una richiesta di scambio in un determinato momento.
 */
public final class ExchangeRequestSnapshot implements Serializable {

    private static final long serialVersionUID = 1L;

    private TimeSlot timeSlot;
    private String lessonDate;
    private List<String> interestedSkills;
    private ExchangeRequestStatus status;

    /** Costruttore necessario per la serializzazione GWT-RPC. */
    private ExchangeRequestSnapshot() {
    }

    public ExchangeRequestSnapshot(ExchangeRequest request) {
        TimeSlot slot = request.getTimeSlot();

        this.timeSlot = slot == null ? null : new TimeSlot(slot.getDay(), slot.getStartTime(), slot.getEndTime());

        this.lessonDate = request.getLessonDate();

        this.interestedSkills = new ArrayList<>();
        for (Tag tag : request.getInterestedSkills()) {
            interestedSkills.add(tag.getName());
        }

        this.status = request.getStatus();
    }

    public TimeSlot getTimeSlot() {
        return timeSlot;
    }

    public String getLessonDate() {
        return lessonDate;
    }

    public List<String> getInterestedSkills() {
        return Collections.unmodifiableList(interestedSkills);
    }

    public ExchangeRequestStatus getStatus() {
        return status;
    }
}