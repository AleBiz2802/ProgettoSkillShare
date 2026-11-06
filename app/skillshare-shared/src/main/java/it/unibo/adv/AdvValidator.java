package it.unibo.adv;

import it.unibo.skill.Tag;
import it.unibo.skill.TagValidator;

import java.util.*;

/** Normalizzazione e validazione degli annunci, condivise da client e server. */
public class AdvValidator {
    /** Passo degli orari di inizio e fine di una fascia, in minuti */
    public static final int SLOT_STEP_MINUTES = 5;
    /** Durata minima di una fascia, in minuti */
    public static final int MIN_SLOT_MINUTES = SLOT_STEP_MINUTES * 6;  // 30 minuti
    /** Minuti in una giornata */
    public static final int MINUTES_PER_DAY = 24 * 60;

    /** Normalizza i campi di un annuncio
     * <p>Criteri di normalizzazione:</p>
     * <ul>
     *     <li>titolo: spazi laterali tolti e sequenze di spazi ridotte a uno spazio singolo;</li>
     *     <li>descrizione: spazi laterali tolti; se assente diventa vuota;</li>
     *     <li>competenze insegnate e controprestazione: nomi normalizzati con {@link TagValidator#normalize(String)};
     *     elementi nulli o con nome vuoto eliminati;</li>
     *     <li>disponibilità: fasce nulle eliminate;</li>
     *     <li>identificativo, autore e data di pubblicazione restano invariati.</li>
     * </ul>
     * @param advert l'annuncio da normalizzare, non {@code null}
     * @return un nuovo annuncio con i campi normalizzati; {@code advert} non viene modificato
     */
    public static Advert normalize(Advert advert) {
        Advert normalizedAdv = new Advert();
        normalizedAdv.setId(advert.getId());
        normalizedAdv.setAuthor(advert.getAuthor());
        normalizedAdv.setTitle(collapseSpaces(advert.getTitle()));
        normalizedAdv.setDescription(advert.getDescription() == null ? "" : advert.getDescription().trim());
        normalizedAdv.setTaughtSkills(normalizeTags(advert.getTaughtSkills()));
        normalizedAdv.setRequestedSkills(normalizeTags(advert.getRequestedSkills()));
        normalizedAdv.setAvailability(nonNullSlots(advert.getAvailability()));
        normalizedAdv.setPublicationDate(advert.getPublicationDate());
        return normalizedAdv;
    }

    /** Verifica se l'annuncio è conforme ai requisiti.
     * <p> L'annuncio viene normalizzato con {@link #normalize(Advert)} prima di essere validato. </p>
     * @param advert l'annuncio da verificare, non {@code null}
     * @param authorTags i tag del profilo dell'autore; {@code null} equivale a nessun tag
     * @return l'elenco ordinato degli errori riscontrati, vuoto se l'annuncio è conforme
     * @see AdvError
     * @implSpec Non controlla il caso di {@code null}
     */
    public static List<AdvError> validate(Advert advert, Collection<Tag> authorTags) {
        Advert adv = normalize(advert);
        List<AdvError> errors = new ArrayList<>();

        if (adv.getTitle().isEmpty())
            errors.add(AdvError.TITLE_MISSING);
        if (adv.getTaughtSkills().isEmpty())
            errors.add(AdvError.TAUGHT_SKILLS_MISSING);
        else if (!profileContainsAll(adv.getTaughtSkills(), authorTags))
            errors.add(AdvError.SKILL_NOT_IN_PROFILE);
        if (adv.getRequestedSkills().isEmpty())
            errors.add(AdvError.REQUESTED_SKILLS_MISSING);
        else if (hasInvalidTag(adv.getRequestedSkills()))
            errors.add(AdvError.INVALID_REQUESTED_SKILL);
        if (adv.getAvailability().isEmpty())
            errors.add(AdvError.AVAILABILITY_MISSING);
        else
            addSlotErrors(adv.getAvailability(), errors);
        return errors;
    }

    private static void addSlotErrors(List<TimeSlot> slots, List<AdvError> errors) {
        Set<TimeSlot> seenSlots = new HashSet<>();  // gli elementi di un set sono unici
        Set<AdvError> slotErrors = EnumSet.noneOf(AdvError.class);

        for (TimeSlot slot : slots) {
            if (!isCompliant(slot))
                slotErrors.add(AdvError.INVALID_TIME_SLOT);
            else if (slot.getDuration() < MIN_SLOT_MINUTES)
                slotErrors.add(AdvError.TIME_SLOT_TOO_SHORT);
            if (!seenSlots.add(slot))
                slotErrors.add(AdvError.TIME_SLOT_DUPLICATE);
        }
        errors.addAll(slotErrors);
    }

    private static boolean isCompliant(TimeSlot slot) {
        return slot.getDay() != null
                && slot.getStartTime() >= 0
                && slot.getEndTime() <= MINUTES_PER_DAY
                && slot.getStartTime() < slot.getEndTime()
                && (slot.getStartTime() % SLOT_STEP_MINUTES) == 0
                && (slot.getEndTime() % SLOT_STEP_MINUTES) == 0;
    }

    /** Verifica se una competenza insegnata è tra i tag del profilo dell'autore.
     * <p> La competenza è nel profilo se è equivalente a uno dei tag, in conformità a {@link TagValidator#areEquivalent(String, String)}.</p>
     * @param skill la competenza da verificare
     * @param authorTags i tag del profilo dell'autore;
     * @return <b>true</b> se il profilo contiene la competenza,
     * <br><b>false</b> se non è presente, se la competenza è {@code null} o ha nome {@code null}, o se l'elenco dei tag è {@code null}
     */
    public static boolean isInProfile(Tag skill, Collection<Tag> authorTags) {
        if (skill == null || skill.getName() == null || authorTags == null)
            return false;
        for (Tag tag : authorTags) {
            if (tag != null && tag.getName() != null && TagValidator.areEquivalent(skill.getName(), tag.getName()))
                return true;
        }
        return false;
    }

    private static boolean profileContainsAll(List<Tag> skills, Collection<Tag> authorTags) {
        for (Tag skill : skills) {
            if (!isInProfile(skill, authorTags))
                return false;
        }
        return true;
    }

    private static boolean hasInvalidTag(List<Tag> tags) {
        for (Tag tag : tags) {
            if (TagValidator.validate(tag.getName()) != null)
                return true;
        }
        return false;
    }
    /** Rimuove spazi laterali e riduce le sequenze di spazi a uno spazio singolo.
     * @param text il testo da normalizzare
     * @return il testo normalizzato; se {@code text} è {@code null} restituisce stringa vuota
     */
    private static String collapseSpaces(String text) {
        return text == null ? "" : text.trim().replaceAll("\\s+", " ");
    }
    /** Normalizza i nomi dei tag, eliminando quelli nulli o con nome vuoto.
     * @param tags la lista di tag da normalizzare
     * @return una nuova lista di tag normalizzati; <br> se <b>tags</b> è {@code null} restituisce una lista vuota
     */
    private static List<Tag> normalizeTags(List<Tag> tags) {
        List<Tag> normalized = new ArrayList<>();
        if (tags == null) return normalized;
        for (Tag tag : tags) {
            if (tag != null && tag.getName() != null){
                String name = TagValidator.normalize(tag.getName());
                if (!name.isEmpty())
                    normalized.add(new Tag(name));
            }
        }
        return normalized;
    }
    /** Rimuove le fasce nulle da una lista di fasce orarie.
     * @param slots la lista di fasce orarie da filtrare
     * @return una nuova lista senza fasce nulle; <br> se <b>slots</b> è {@code null} restituisce una lista vuota
     */
    private static List<TimeSlot> nonNullSlots(List<TimeSlot> slots) {
        List<TimeSlot> result = new ArrayList<>();
        if (slots == null) return result;
        for (TimeSlot slot : slots) {
            if (slot != null)
                result.add(slot);
        }
        return result;
    }
}
