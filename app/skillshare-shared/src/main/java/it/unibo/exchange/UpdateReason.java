package it.unibo.exchange;

/** Motivo di un aggiornamento di una richiesta di scambio */
public enum UpdateReason {
    /** La richiesta è stata inviata. */
    SENT(UpdateAuthor.STUDENT, ExchangeRequestStatus.WAITING, "Richiesta inviata"),
    /** Lo studente ha modificato la richiesta. */
    MODIFIED(UpdateAuthor.STUDENT, ExchangeRequestStatus.WAITING, "Richiesta modificata"),
    /** Lo studente ha ritirato la richiesta. */
    RETREATED(UpdateAuthor.STUDENT, ExchangeRequestStatus.RETREATED, "Richiesta ritirata"),
    /** L'insegnante ha accettato la richiesta. */
    ACCEPTED(UpdateAuthor.TEACHER, ExchangeRequestStatus.ACCEPTED, "Richiesta accettata"),
    /** L'insegnante ha rifiutato la richiesta. */
    REJECTED(UpdateAuthor.TEACHER, ExchangeRequestStatus.REJECTED, "Richiesta rifiutata"),
    /** La lezione si sovrappone a uno scambio accettato dell'insegnante. */
    TEACHER_BUSY(UpdateAuthor.SYSTEM, ExchangeRequestStatus.INVALIDATED, "Si sovrappone ad uno scambio accettato dell'insegnante"),
    /** La lezione si sovrappone a uno scambio accettato dello studente. */
    STUDENT_BUSY(UpdateAuthor.SYSTEM, ExchangeRequestStatus.INVALIDATED, "Si sovrappone ad uno scambio accettato dello studente"),
    /** La fascia oraria della richiesta è stata modificata o rimossa dall'annuncio. */
    SLOT_REMOVED(UpdateAuthor.SYSTEM, ExchangeRequestStatus.INVALIDATED, "Fascia oraria modificata o rimossa dall'annuncio"),
    /** La lezione è iniziata senza che la richiesta fosse accettata. */
    LESSON_STARTED(UpdateAuthor.SYSTEM, ExchangeRequestStatus.INVALIDATED, "Orario di inizio superato"),
    /** Il profilo dello studente e la controprestazione dell'annuncio non hanno più tag in comune. */
    NO_COMMON_SKILLS(UpdateAuthor.SYSTEM, ExchangeRequestStatus.CANCELLED, "Nessun tag in comune con la controprestazione"),
    /** Una Competenza di interesse della richiesta è stata rimossa dall'annuncio. */
    INTEREST_SKILL_REMOVED(UpdateAuthor.SYSTEM, ExchangeRequestStatus.INVALIDATED, "Competenza di interesse rimossa dall'annuncio"),
    /** L'insegnante ha rimosso l'annuncio. */
    ADVERT_REMOVED(UpdateAuthor.SYSTEM, ExchangeRequestStatus.REJECTED, "Annuncio rimosso");

    private final UpdateAuthor author;
    private final ExchangeRequestStatus status;
    private final String label;

    UpdateReason(UpdateAuthor author, ExchangeRequestStatus status, String label) {
        this.author = author;
        this.status = status;
        this.label = label;
    }

    /** @return il responsabile degli aggiornamenti con questo motivo */
    public UpdateAuthor getAuthor() {
        return author;
    }

    /** @return lo stato della richiesta dopo un aggiornamento con questo motivo */
    public ExchangeRequestStatus getStatus() {
        return status;
    }

    /** @return l'etichetta da mostrare all'utente, ad esempio {@code Richiesta inviata} */
    public String getLabel() {
        return label;
    }
}