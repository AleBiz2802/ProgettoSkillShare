package it.unibo.exchange;

import it.unibo.adv.TimeSlot;
import it.unibo.adv.Weekday;
import it.unibo.skill.Tag;
import it.unibo.skill.TagValidator;

import java.util.ArrayList;
import java.util.List;

/** Normalizzazione e validazione delle richieste di scambio, condivise da client e server. */
public class ExchangeRequestValidator {

    /**
     * Normalizza i campi di una richiesta di scambio
     * <p>Criteri di normalizzazione:</p>
     * <ul>
     *     <li>messaggio: spazi laterali tolti; se assente diventa vuoto;</li>
     *     <li>competenze di interesse: elementi nulli o con nome vuoto eliminati;</li>
     *     <li>tutti gli altri campi restano invariati.</li>
     * </ul>
     * @param request la richiesta da normalizzare, non {@code null}
     * @return una nuova richiesta con i campi normalizzati; {@code request} non viene modificata
     */
    public static ExchangeRequest normalize(ExchangeRequest request) {
        ExchangeRequest normalized = new ExchangeRequest();
        normalized.setId(request.getId());
        normalized.setAdvertId(request.getAdvertId());
        normalized.setStudentUsername(request.getStudentUsername());
        normalized.setTeacherUsername(request.getTeacherUsername());
        normalized.setTimeSlot(request.getTimeSlot());
        normalized.setLessonDate(request.getLessonDate());
        normalized.setInterestedSkills(namedTags(request.getInterestedSkills()));
        normalized.setOfferedSkills(request.getOfferedSkills());
        normalized.setInitialMessage(request.getInitialMessage() == null ? "" : request.getInitialMessage().trim());
        normalized.setStatus(request.getStatus());
        return normalized;
    }

    /**
     * Verifica se la richiesta è conforme ai requisiti.
     * <p>La richiesta viene normalizzata con {@link #normalize(ExchangeRequest)} prima di essere validata.</p>
     * <p>Non verifica le regole che dipendono dai dati del server (annuncio, profilo, altre richieste, orologio).</p>
     * @param request la richiesta da verificare, non {@code null}
     * @return l'elenco ordinato degli errori riscontrati, vuoto se la richiesta è conforme
     * @implSpec Non controlla il caso di {@code null}
     * @see ExchangeRequestError
     */
    public static List<ExchangeRequestError> validate(ExchangeRequest request) {
        ExchangeRequest normalized = normalize(request);
        List<ExchangeRequestError> errors = new ArrayList<>();

        if (normalized.getAdvertId() == null || normalized.getAdvertId().trim().isEmpty()) {
            errors.add(ExchangeRequestError.INVALID_REQUEST);
        }

        errors.addAll(validateEditableFields(normalized.getTimeSlot(), normalized.getLessonDate(), normalized.getInterestedSkills()));

        if (normalized.getInitialMessage().isEmpty()) {
            errors.add(ExchangeRequestError.MESSAGE_MISSING);
        }

        return errors;
    }

    /**
     * Verifica la conformità dei campi modificabili di una richiesta di scambio.
     * @param slot             la fascia oraria della lezione
     * @param lessonDate       la data della lezione
     * @param interestedSkills le competenze di interesse
     * @return l'elenco ordinato degli errori riscontrati
     */
    public static List<ExchangeRequestError> validateEditableFields(TimeSlot slot, String lessonDate, List<Tag> interestedSkills) {

        List<ExchangeRequestError> errors = validateLesson(slot, lessonDate);

        if (namedTags(interestedSkills).isEmpty()) {
            errors.add(ExchangeRequestError.INTEREST_SKILLS_MISSING);
        }

        return errors;
    }

    /**
     * Verifica che fascia oraria e data identifichino una lezione.
     * <p> La data deve esistere nel formato ISO YYYY-MM-DD e cadere nel giorno della settimana della fascia. </p>
     * @param slot       la fascia oraria della lezione
     * @param lessonDate la data della lezione
     * @return l'elenco ordinato degli errori riscontrati, vuoto se la lezione è conforme, cioè se
     * {@link Lesson#parse(TimeSlot, String)} ne ricava una; <br> il giorno della settimana non viene confrontato se la
     * fascia manca
     */
    public static List<ExchangeRequestError> validateLesson(TimeSlot slot, String lessonDate) {
        List<ExchangeRequestError> errors = new ArrayList<>();
        boolean slotMissing = slot == null || slot.getDay() == null;
        if (slotMissing) {
            errors.add(ExchangeRequestError.TIME_SLOT_MISSING);
        }
        Weekday dateWeekday = Lesson.weekdayOf(lessonDate);
        if (dateWeekday == null || (!slotMissing && dateWeekday != slot.getDay())) {
            errors.add(ExchangeRequestError.INVALID_LESSON_DATE);
        }
        return errors;
    }

    /**
     * Determina le <i>competenze di un utente comprese nella controprestazione di un annuncio</i>: <br> sono le
     * <b>competenze offerte</b> della richiesta.
     * @param skills          le competenze del profilo dell'utente
     * @param requestedSkills i tag della controprestazione dell'annuncio
     * @return le competenze offerte, senza duplicati e con i nomi usati nel profilo; <br> vuoto se non ce ne sono
     * @see TagValidator#findEquivalent(java.util.Collection, String)
     */
    public static List<Tag> compatibleSkills(List<Tag> skills, List<Tag> requestedSkills) {
        List<Tag> offered = new ArrayList<>();
        if (skills == null || requestedSkills == null) {
            return offered;
        }
        for (Tag skill : skills) {
            if (skill != null && skill.getName() != null && !skill.getName()
                    .trim()
                    .isEmpty() && TagValidator.findEquivalent(requestedSkills, skill.getName()) != null && TagValidator.findEquivalent(offered, skill.getName()) == null) {
                offered.add(new Tag(skill.getName()));
            }
        }
        return offered;
    }

    /** Copia le competenze con un nome, scartando quelle nulle o con nome vuoto. */
    public static List<Tag> namedTags(List<Tag> tags) {
        List<Tag> named = new ArrayList<>();
        if (tags == null) {
            return named;
        }
        for (Tag tag : tags) {
            if (tag != null && tag.getName() != null && !tag.getName().trim().isEmpty()) {
                named.add(tag);
            }
        }
        return named;
    }

    /**
     * Controlla se la data è conforme al formato ISO 8601 (YYYY-MM-DD).
     * @param date la data da controllare
     * @return {@code true} se la data è conforme, {@code false} altrimenti
     * @see Lesson#isIsoFormat(String)
     */
    public static boolean checkISOCompliance(String date) {
        return Lesson.isIsoFormat(date);
    }
}
