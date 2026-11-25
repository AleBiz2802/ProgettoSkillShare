package it.unibo.exchange;

import it.unibo.adv.TimeSlot;
import it.unibo.adv.Weekday;
import it.unibo.skill.Tag;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Normalizzazione e validazione delle richieste di scambio, condivise da client e server. */
public class ExchangeRequestValidator {
    /** Giorni della settimana indicizzati a partire dalla domenica, come li restituisce {@link Date#getDay()} */
    private static final Weekday[] FROM_SUNDAY = {
            Weekday.SUNDAY, Weekday.MONDAY, Weekday.TUESDAY, Weekday.WEDNESDAY, Weekday.THURSDAY, Weekday.FRIDAY, Weekday.SATURDAY
    };
    /**
     * Primo anno accettato per la data della lezione.
     * <p>Prima del 1582 {@link Date} usa sulla JVM il calendario giuliano, che non concorda con quello gregoriano di
     * {@code java.time} usato dal server.</p>
     */
    private static final int MIN_YEAR = 1900;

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
        normalized.setRequesterUsername(request.getRequesterUsername());
        normalized.setRecipientUsername(request.getRecipientUsername());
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
     * @see ExchangeRequestError
     * @implSpec Non controlla il caso di {@code null}
     */
    public static List<ExchangeRequestError> validate(ExchangeRequest request) {
        ExchangeRequest normalized = normalize(request);
        List<ExchangeRequestError> errors = new ArrayList<>();

        if (normalized.getAdvertId() == null || normalized.getAdvertId().trim().isEmpty()) {
            errors.add(ExchangeRequestError.INVALID_REQUEST);
        }
        errors.addAll(validateLesson(normalized.getTimeSlot(), normalized.getLessonDate()));
        if (normalized.getInterestedSkills().isEmpty()) {
            errors.add(ExchangeRequestError.INTEREST_SKILLS_MISSING);
        }
        if (normalized.getInitialMessage().isEmpty()) {
            errors.add(ExchangeRequestError.MESSAGE_MISSING);
        }
        return errors;
    }

    /**
     * Verifica che fascia oraria e data identifichino una lezione.
     * <p> La data deve esistere nel formato ISO YYYY-MM-DD e cadere nel giorno della settimana della fascia. </p>
     * @param slot       la fascia oraria della lezione
     * @param lessonDate la data della lezione
     * @return l'elenco ordinato degli errori riscontrati, vuoto se la lezione è conforme; <br> il giorno della
     * settimana non viene confrontato se la fascia manca
     */
    public static List<ExchangeRequestError> validateLesson(TimeSlot slot, String lessonDate) {
        List<ExchangeRequestError> errors = new ArrayList<>();
        boolean slotMissing = slot == null || slot.getDay() == null;
        if (slotMissing) {
            errors.add(ExchangeRequestError.TIME_SLOT_MISSING);
        }
        Weekday dateWeekday = weekdayOf(lessonDate);
        if (dateWeekday == null || (!slotMissing && dateWeekday != slot.getDay())) {
            errors.add(ExchangeRequestError.INVALID_LESSON_DATE);
        }
        return errors;
    }

    /** Copia le competenze con un nome, scartando quelle nulle o con nome vuoto. */
    private static List<Tag> namedTags(List<Tag> tags) {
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
     * Calcola il giorno della settimana di una data, senza {@code java.time} che non è disponibile in GWT.
     * @param date la data nel formato ISO YYYY-MM-DD, con anno a partire da {@value #MIN_YEAR}
     * @return il giorno della settimana, o <br> {@code null} se la data è {@code null}, non è nel formato o non esiste
     */
    @SuppressWarnings("deprecation")
    private static Weekday weekdayOf(String date) {
        if(!checkISOCompliance(date)) {
            return null;
        }
        int year = Integer.parseInt(date.substring(0, 4));  // YYYY -
        int month = Integer.parseInt(date.substring(5, 7)); // MM   -
        int day = Integer.parseInt(date.substring(8, 10));  // DD
        if (year < MIN_YEAR) {
            return null;
        }
        Date parsed = new Date(year - 1900, month - 1, day);
        // Il costruttore sposta le date inesistenti (30 febbraio, mese 13...) sul mese successivo
        if (parsed.getMonth() != month - 1 || parsed.getDate() != day) {
            return null;
        }
        return FROM_SUNDAY[parsed.getDay()];
    }

    /**
     * Controlla se la data è conforme al formato ISO 8601 (YYYY-MM-DD).
     * @param date la data da controllare
     * @return {@code true} se la data è conforme, {@code false} altrimenti
     */
    public static  boolean checkISOCompliance(String date) {
        if (date == null || date.length() != 10 || date.charAt(4) != '-' || date.charAt(7) != '-') {
            return false;
        }
        for (int i = 0; i < date.length(); i++) {
            if (i != 4 && i != 7 && (date.charAt(i) < '0' || date.charAt(i) > '9')) {
                return false;
            }
        }
        return true;
    }
}
