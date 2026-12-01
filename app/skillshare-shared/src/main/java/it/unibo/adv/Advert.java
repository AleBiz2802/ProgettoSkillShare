package it.unibo.adv;

import it.unibo.skill.Tag;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Modello di Annuncio pubblicato da un insegnante
 * <p> Le competenze insegnate e la controprestazione sono collezioni di {@link Tag};</p>
 * <p> La disponibilità è una collezione di {@link TimeSlot}. </p>
 * <p> Le regole di normalizzazione e di conformità dei campi sono quelle dell'{@link AdvValidator}. </p>
 */
public class Advert implements Serializable {

    private static final long serialVersionUID = -2753414960355963753L;

    private String id;
    private String author; //  username dell'autore
    private String title;
    private String description;
    private List<Tag> taughtSkills = new ArrayList<>();
    private List<Tag> requestedSkills = new ArrayList<>();
    private List<TimeSlot> availability = new ArrayList<>();
    private Date publicationDate;
    private AdvertStatus status = AdvertStatus.PUBLISHED;

    public Advert() {}

    /** Imposta le competenze insegnate.
     * @param taughtSkills le nuove competenze; se è {@code null} le competenze restano invariate
     */
    public void setTaughtSkills(List<Tag> taughtSkills) {
        if (taughtSkills != null) this.taughtSkills = new ArrayList<>(taughtSkills);
    }

    /** Imposta i tag della controprestazione.
     * @param requestedSkills i nuovi tag; se è {@code null} la controprestazione resta invariata
     */
    public void setRequestedSkills(List<Tag> requestedSkills) {
        if (requestedSkills != null) this.requestedSkills = new ArrayList<>(requestedSkills);
    }

    /** Imposta la disponibilità oraria.
     * @param availability le nuove fasce; se è {@code null} la disponibilità resta invariata
     */
    public void setAvailability(List<TimeSlot> availability) {
        if (availability != null) this.availability = new ArrayList<>(availability);
    }

    //  GETTER
    public String getId() { return id; }
    public String getAuthor() { return author; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public List<Tag> getTaughtSkills() { return taughtSkills; }
    public List<Tag> getRequestedSkills() { return requestedSkills; }
    public List<TimeSlot> getAvailability() { return availability; }
    public Date getPublicationDate() { return publicationDate; }
    public AdvertStatus getStatus() { return status == null ? AdvertStatus.PUBLISHED : status; }

    //  SETTER
    public void setId(String id) { this.id = id; }
    public void setAuthor(String author) { this.author = author; }
    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setPublicationDate(Date publicationDate) { this.publicationDate = publicationDate; }
    public void setStatus(AdvertStatus status) { this.status = status; }
}
