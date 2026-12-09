package it.unibo.exchange;

import it.unibo.adv.TimeSlot;
import it.unibo.skill.Tag;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/** Rappresenta una richiesta di scambio relativa a un annuncio. */
public class ExchangeRequest implements Serializable {
    private static final long serialVersionUID = 6485845900297971090L;
    private String id;
    private String advertId;
    /** Studente: l'utente che ha inviato la richiesta e impara. */
    private String studentUsername;
    /** Insegnante: l'autore dell'annuncio, che insegna. */
    private String teacherUsername;
    private TimeSlot timeSlot;
    /** Data della lezione nel formato ISO YYYY-MM-DD. Esempio: 2026-12-07. */
    private String lessonDate;
    private List<Tag> interestedSkills = new ArrayList<>();
    private List<Tag> offeredSkills = new ArrayList<>();
    private String initialMessage;
    /** Aggiornamenti della richiesta in ordine cronologico */
    private List<ExchangeRequestUpdate> updates = new ArrayList<>();
    /** Flag che dimostra se la richiesta e recensionata */
    private boolean reviewed = false;

    /** Costruttore necessario per la serializzazione GWT-RPC. */
    public ExchangeRequest() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public boolean isReviewed() {
        return reviewed;
    }

    public void setReviewed(boolean reviewed) {
        this.reviewed = reviewed;
    }

    public String getAdvertId() {
        return advertId;
    }

    public void setAdvertId(String advertId) {
        this.advertId = advertId;
    }

    public String getStudentUsername() {
        return studentUsername;
    }

    public void setStudentUsername(String studentUsername) {
        this.studentUsername = studentUsername;
    }

    public String getTeacherUsername() {
        return teacherUsername;
    }

    public void setTeacherUsername(String teacherUsername) {
        this.teacherUsername = teacherUsername;
    }

    public TimeSlot getTimeSlot() {
        return timeSlot;
    }

    public void setTimeSlot(TimeSlot timeSlot) {
        this.timeSlot = timeSlot;
    }

    public String getLessonDate() {
        return lessonDate;
    }

    public void setLessonDate(String lessonDate) {
        this.lessonDate = lessonDate;
    }

    /**
     * Restituisce la lezione della richiesta, cioè la sua fascia nella sua data.
     * <p>Fascia e data restano separate perché la richiesta può contenerle ancora non valide.</p>
     * @return la lezione, o <br> {@code null} se fascia e data non ne identificano una
     * @see Lesson#parse(TimeSlot, String)
     */
    public Lesson getLesson() {
        return Lesson.parse(timeSlot, lessonDate);
    }

    public List<Tag> getInterestedSkills() {
        return interestedSkills;
    }

    public void setInterestedSkills(List<Tag> interestedSkills) {
        this.interestedSkills = interestedSkills == null ? new ArrayList<>() : new ArrayList<>(interestedSkills);
    }

    public List<Tag> getOfferedSkills() {
        return offeredSkills;
    }

    public void setOfferedSkills(List<Tag> offeredSkills) {
        this.offeredSkills = offeredSkills == null ? new ArrayList<>() : new ArrayList<>(offeredSkills);
    }

    public String getInitialMessage() {
        return initialMessage;
    }

    public void setInitialMessage(String initialMessage) {
        this.initialMessage = initialMessage;
    }

    /**
     * Registra un aggiornamento in coda agli altri
     * @param update l'aggiornamento da registrare
     */
    public void record(ExchangeRequestUpdate update) {
        updates.add(update);
    }

    /** @return gli aggiornamenti della richiesta in ordine cronologico */
    public List<ExchangeRequestUpdate> getUpdates() {
        return Collections.unmodifiableList(updates);
    }

    /** @return lo stato dell'ultimo aggiornamento, {@code null} se non ce ne sono */
    public ExchangeRequestStatus getStatus() {
        return updates.isEmpty() ? null : updates.get(updates.size() - 1).getStatus();
    }

    /** @return {@code true} se lo stato è modificabile */
    public boolean isEditable() {
        ExchangeRequestStatus status = getStatus();
        return status != null && status.isEditable();
    }

    /** @return l'istante del primo aggiornamento, cioè l'invio della richiesta; {@code null} se non ce ne sono */
    public Date getSentAt() {
        return updates.isEmpty() ? null : updates.get(0).getAt();
    }

    /** @return l'istante dell'ultimo aggiornamento, {@code null} se non ce ne sono */
    public Date getUpdatedAt() {
        return updates.isEmpty() ? null : updates.get(updates.size() - 1).getAt();
    }
}
