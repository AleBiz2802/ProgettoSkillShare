package it.unibo.exchange;

import com.google.gwt.user.client.rpc.GwtTransient;
import it.unibo.adv.TimeSlot;
import it.unibo.skill.Tag;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * Rappresenta una richiesta di scambio relativa a un annuncio.
 */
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
    private ExchangeRequestStatus status;
    /** Istante di invio della richiesta. {@code null} nelle richieste salvate prima della sua introduzione. */
    private Date sentAt;
    private Date updatedAt;

    /** Storico delle modifiche confermate dallo studente. */
    @GwtTransient
    private List<ExchangeRequestModification> history = new ArrayList<>();

    /** Costruttore necessario per la serializzazione GWT-RPC. */
    public ExchangeRequest() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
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

    public ExchangeRequestStatus getStatus() {
        return status;
    }

    /**
     * Cambia lo stato della richiesta e ne registra l'istante in {@code updatedAt}: è l'unico modo di cambiarlo.
     * <p> Se la richiesta ha già lo stato indicato non registra nulla.</p>
     * @param status il nuovo stato
     * @param at     l'istante del cambio di stato
     */
    public void changeStatus(ExchangeRequestStatus status, Date at) {
        if (this.status == status) {
            return;
        }
        this.status = status;
        this.updatedAt = at;
    }

    public Date getSentAt() {
        return sentAt;
    }

    public void setSentAt(Date sentAt) {
        this.sentAt = sentAt;
    }

    public Date getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Date updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * Restituisce lo storico delle modifiche in ordine cronologico. Le richieste persistite prima dell'introduzione
     * dello storico restituiscono una lista vuota.
     */
    public List<ExchangeRequestModification> getHistory() {
        return history == null ? Collections.emptyList() : Collections.unmodifiableList(history);
    }

    /** Imposta una copia dello storico delle modifiche. */
    void setHistory(List<ExchangeRequestModification> history) {
        this.history = new ArrayList<>(history);
    }
}
