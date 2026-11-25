package it.unibo.exchange;

import it.unibo.adv.AdvInterface;
import it.unibo.adv.Advert;
import it.unibo.adv.TimeSlot;
import it.unibo.database.TransactionRunner;
import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import it.unibo.profile.AuthenticationInterface;
import it.unibo.profile.User;
import it.unibo.skill.Tag;
import it.unibo.skill.TagValidator;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Gestisce la creazione delle richieste di scambio.
 * <p>
 * Verifica che la richiesta rispetti le regole della user story e la salva tramite {@link ExchangeRequestRepository}.
 * </p>
 * <p>
 * Uno scambio è <i>concluso</i> quando la richiesta è {@link ExchangeRequestStatus#ACCEPTED} e la lezione, <br> cioè
 * data più fascia oraria della richiesta, è terminata: non esiste uno stato dedicato.
 * </p>
 */
public class ExchangeRequestManager {
    private final ExchangeRequestRepository requests;
    /** Repository degli annunci */
    private final AdvInterface adverts;
    /** Repository degli utenti */
    private final AuthenticationInterface users;
    private final TransactionRunner transactions;
    private final Clock clock; // Orologio per stabilire se una lezione è iniziata o conclusa

    /**
     * Costruisce un {@code ExchangeRequestManager} che usa l'orologio di sistema.
     * @param requests     repository delle <i>richieste</i>: non {@code null}
     * @param adverts      repository degli <i>annunci</i>: non {@code null}
     * @param users        repository degli <i>utenti</i>: non {@code null}
     * @param transactions esecutore delle <i>transazioni</i>: non {@code null}
     */
    ExchangeRequestManager(ExchangeRequestRepository requests, AdvInterface adverts, AuthenticationInterface users, TransactionRunner transactions) {
        this(requests, adverts, users, transactions, Clock.systemDefaultZone());
    }

    /**
     * Costruisce un {@code ExchangeRequestManager} con l'orologio indicato.
     * @param clock orologio con cui confrontare gli orari delle lezioni: non {@code null}
     * @see #ExchangeRequestManager(ExchangeRequestRepository, AdvInterface, AuthenticationInterface, TransactionRunner)
     */
    ExchangeRequestManager(ExchangeRequestRepository requests, AdvInterface adverts, AuthenticationInterface users, TransactionRunner transactions, Clock clock) {
        this.requests = requests;
        this.adverts = adverts;
        this.users = users;
        this.transactions = transactions;
        this.clock = clock;
    }

    /**
     * @return il tag di {@code tags} equivalente a {@code tag} secondo {@link TagValidator#areEquivalent}, o
     * {@code null}
     */
    private static Tag findEquivalent(List<Tag> tags, Tag tag) {
        for (Tag candidate : tags) {
            if (isNamed(candidate) && TagValidator.areEquivalent(candidate.getName(), tag.getName())) {
                return candidate;
            }
        }
        return null;
    }

    private static boolean isNamed(Tag tag) {
        return tag != null && !isBlank(tag.getName());
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    /** @return la lezione della richiesta, o <br> {@code null} se fascia o data non sono valide */
    private static Lesson lessonOf(ExchangeRequest request) {
        return Lesson.parse(request.getLessonDate(), request.getTimeSlot());
    }

    /**
     * Crea e salva una richiesta di scambio per l'annuncio indicato.
     * @param request dati compilati dall'utente; identificativo, richiedente, destinatario, competenze offerte e stato
     *                sono ignorati
     * @param email   email dell'utente richiedente
     * @return la richiesta salvata, con lo stato {@link ExchangeRequestStatus#WAITING} e i campi assegnati dal server
     * @throws AuthException            con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non
     *                                  esiste
     * @throws ExchangeRequestException con {@link ExchangeRequestError#INVALID_REQUEST} se la richiesta è {@code null},
     *                                  oppure con l'elenco di tutti gli errori di
     *                                  {@link ExchangeRequestValidator#validate(ExchangeRequest)} se non è conforme; <br>
     *                                  altrimenti con il primo errore riscontrato, nell'ordine:
     *                                  {@link ExchangeRequestError#ADVERT_NOT_AVAILABLE} (annuncio inesistente o
     *                                  dell'utente stesso), {@link ExchangeRequestError#TIME_SLOT_NOT_AVAILABLE},
     *                                  {@link ExchangeRequestError#INTEREST_SKILL_NOT_AVAILABLE},
     *                                  {@link ExchangeRequestError#NO_COMPATIBLE_SKILLS},
     *                                  {@link ExchangeRequestError#LESSON_ALREADY_STARTED},
     *                                  {@link ExchangeRequestError#REQUEST_REJECTED} o
     *                                  {@link ExchangeRequestError#OPEN_REQUEST_EXISTS} (richieste già presenti
     *                                  dell'utente per l'annuncio), {@link ExchangeRequestError#DATE_OCCUPIED}
     * @implNote Lettura dei dati, validazione e salvataggio avvengono nella stessa <b>transazione</b>: con la richiesta
     * rifiutata non viene modificato nulla. <br> Le sovrapposizioni con gli impegni del richiedente non impediscono
     * l'invio: si rilevano con {@link #findCommitmentOverlaps(String, TimeSlot, String)}.
     */
    public ExchangeRequest createRequest(ExchangeRequest request, String email) throws AuthException, ExchangeRequestException {
        return transactions.<ExchangeRequest,AuthException,ExchangeRequestException>call(() -> {
            User requester = users.requireProfile(email);
            ExchangeRequest form = validateAndNormalize(request);
            Lesson lesson = Objects.requireNonNull(lessonOf(form), "Data già validata da ExchangeRequestValidator");
            Advert advert = requireAdvertOfAnotherUser(form.getAdvertId(), requester);
            if (!advert.getAvailability().contains(lesson.slot())) {
                throw new ExchangeRequestException(ExchangeRequestError.TIME_SLOT_NOT_AVAILABLE);
            }
            List<Tag> interests = requireTaughtInterests(advert, form.getInterestedSkills());
            List<Tag> offered = requireCompatibleSkills(advert, requester);
            if (!lesson.start().isAfter(LocalDateTime.now(clock))) {
                throw new ExchangeRequestException(ExchangeRequestError.LESSON_ALREADY_STARTED);
            }
            requireNoBlockingRequest(advert.getId(), requester.getUsername());
            if (!acceptedOverlapping(advert.getAuthor(), lesson).isEmpty()) {
                throw new ExchangeRequestException(ExchangeRequestError.DATE_OCCUPIED);
            }

            ExchangeRequest created = new ExchangeRequest();
            created.setId(UUID.randomUUID().toString());
            created.setAdvertId(advert.getId());
            created.setRequesterUsername(requester.getUsername());
            created.setRecipientUsername(advert.getAuthor());
            created.setTimeSlot(lesson.slot());
            created.setLessonDate(lesson.date().toString());
            created.setInterestedSkills(interests);
            created.setOfferedSkills(offered);
            created.setInitialMessage(form.getInitialMessage());
            created.setStatus(ExchangeRequestStatus.WAITING);
            requests.saveRequest(created);
            return created;
        });
    }

    /** Verifica che l'annuncio esista e che il suo autore sia un altro utente. */
    private Advert requireAdvertOfAnotherUser(String advertId, User requester) throws ExchangeRequestException {
        Advert advert = adverts.searchAdvertById(advertId);
        if (advert == null || Objects.equals(advert.getAuthor(), requester.getUsername())) {
            throw new ExchangeRequestException(ExchangeRequestError.ADVERT_NOT_AVAILABLE);
        }
        return advert;
    }

    /** Verifica che la lezione non sia già iniziata. */
    private void requireNotStarted(Lesson lesson) throws ExchangeRequestException {

    }

    /**
     * Restituisce gli scambi accettati del richiedente che si sovrappongono a una lezione.
     * @param email      email dell'utente richiedente
     * @param slot       fascia oraria della lezione
     * @param lessonDate data della lezione, nel formato ISO YYYY-MM-DD
     * @return gli scambi accettati, come studente o come insegnante, che si sovrappongono alla lezione; <br> lista
     * vuota se non ce ne sono
     * @throws AuthException            con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non
     *                                  esiste
     * @throws ExchangeRequestException con gli errori di
     *                                  {@link ExchangeRequestValidator#validateLesson(TimeSlot, String)} se fascia e
     *                                  data non identificano una lezione
     */
    public List<ExchangeRequest> findCommitmentOverlaps(String email, TimeSlot slot, String lessonDate) throws AuthException, ExchangeRequestException {
        User requester = users.requireProfile(email);
        List<ExchangeRequestError> errors = ExchangeRequestValidator.validateLesson(slot, lessonDate);
        if (!errors.isEmpty()) {
            throw new ExchangeRequestException(errors);
        }
        return acceptedOverlapping(requester.getUsername(), Objects.requireNonNull(Lesson.parse(lessonDate, slot), "Data già validata da ExchangeRequestValidator"));
    }

    /**
     * Valida la richiesta e ne restituisce la copia normalizzata.
     * @param request richiesta compilata dall'utente
     * @return la copia normalizzata della richiesta
     * @throws ExchangeRequestException con {@link ExchangeRequestError#INVALID_REQUEST} se la richiesta è {@code null},
     *                                  oppure con l'elenco di tutti gli errori riscontrati se non è conforme
     */
    private ExchangeRequest validateAndNormalize(ExchangeRequest request) throws ExchangeRequestException {
        if (request == null) {
            throw new ExchangeRequestException(ExchangeRequestError.INVALID_REQUEST);
        }
        List<ExchangeRequestError> errors = ExchangeRequestValidator.validate(request);
        if (!errors.isEmpty()) {
            throw new ExchangeRequestException(errors);
        }
        return ExchangeRequestValidator.normalize(request);
    }

    /**
     * Verifica che le competenze di interesse siano tra quelle insegnate nell'annuncio.
     * @return le competenze di interesse, senza duplicati e con i nomi usati nell'annuncio
     */
    private List<Tag> requireTaughtInterests(Advert advert, List<Tag> interests) throws ExchangeRequestException {
        List<Tag> selected = new ArrayList<>();
        for (Tag interest : interests) {
            Tag taught = findEquivalent(advert.getTaughtSkills(), interest);
            if (taught == null) {
                throw new ExchangeRequestException(ExchangeRequestError.INTEREST_SKILL_NOT_AVAILABLE);
            }
            if (findEquivalent(selected, taught) == null) {
                selected.add(new Tag(taught.getName()));
            }
        }
        return selected;
    }

    /**
     * Determina le competenze del richiedente comprese nella controprestazione dell'annuncio.
     * @return le competenze offerte, senza duplicati e con i nomi usati nel profilo
     * @throws ExchangeRequestException con {@link ExchangeRequestError#NO_COMPATIBLE_SKILLS} se non ce ne sono
     */
    private List<Tag> requireCompatibleSkills(Advert advert, User applicant) throws ExchangeRequestException {
        List<Tag> offered = new ArrayList<>();
        for (Tag skill : applicant.getTag()) { //                                               evita duplicati
            if (isNamed(skill) && findEquivalent(advert.getRequestedSkills(), skill) != null && findEquivalent(offered, skill) == null) {
                offered.add(new Tag(skill.getName()));
            }
        }
        if (offered.isEmpty()) {
            throw new ExchangeRequestException(ExchangeRequestError.NO_COMPATIBLE_SKILLS);
        }
        return offered;
    }

    /**
     * Applica le regole sulle richieste già presenti dell'utente per l'annuncio:
     * <p>
     * Una richiesta {@link ExchangeRequestStatus#REJECTED} chiude l'annuncio all'utente, <br> una aperta impedisce di
     * inviarne un'altra;
     * </p>
     * <p>Richieste {@link ExchangeRequestStatus#RETREATED}, {@link ExchangeRequestStatus#CANCELLED} e scambi conclusi
     * non impediscono nulla.</p>
     */
    private void requireNoBlockingRequest(String advertId, String requesterUsername) throws ExchangeRequestException {
        for (ExchangeRequest existing : requests.findRequestsByAdvertId(advertId)) {
            if (!Objects.equals(requesterUsername, existing.getRequesterUsername())) {
                continue;
            }
            if (existing.getStatus() == ExchangeRequestStatus.REJECTED) {
                throw new ExchangeRequestException(ExchangeRequestError.REQUEST_REJECTED);
            }
            if (isOpen(existing)) {
                throw new ExchangeRequestException(ExchangeRequestError.OPEN_REQUEST_EXISTS);
            }
        }
    }

    /**
     * Una richiesta è <i>OPEN</i> se lo scambio non è ancora concluso e è in uno dei seguenti stati:
     * <ul>
     *     <li>{@link ExchangeRequestStatus#WAITING}</li>
     *     <li>{@link ExchangeRequestStatus#INVALIDATED}</li>
     *     <li>{@link ExchangeRequestStatus#ACCEPTED}</li>
     * </ul>
     */
    private boolean isOpen(ExchangeRequest request) {
        ExchangeRequestStatus status = request.getStatus();
        if (status == ExchangeRequestStatus.WAITING || status == ExchangeRequestStatus.INVALIDATED) {
            return true;
        }
        if (status != ExchangeRequestStatus.ACCEPTED) {
            return false;
        }
        Lesson lesson = lessonOf(request);
        return lesson == null || lesson.end().isAfter(LocalDateTime.now(clock));
    }

    /**
     * Restituisce le richieste {@link ExchangeRequestStatus#ACCEPTED} dell'utente che si sovrappongono a una lezione.
     * @param username l'username dell'utente
     * @param lesson   la lezione da verificare
     * @return la lista delle richieste accettate che si sovrappongono alla lezione
     */
    private List<ExchangeRequest> acceptedOverlapping(String username, Lesson lesson) {
        return requests.findAcceptedRequestsByUser(username).stream().filter(accepted -> {
            Lesson other = lessonOf(accepted);
            return other != null && lesson.overlaps(other);
        }).collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * Lezione di una richiesta
     * @param date la data della lezione
     * @param slot la fascia oraria della lezione
     */
    private record Lesson(LocalDate date, TimeSlot slot) {

        /**
         * @return la lezione, o <br> {@code null} se la fascia è {@code null} o la data non è nel formato <i>ISO
         * YYYY-MM-DD</i>
         */
        static Lesson parse(String date, TimeSlot slot) {
            if (date == null || slot == null) {
                return null;
            }
            try {
                return new Lesson(LocalDate.parse(date), slot);
            } catch (DateTimeParseException e) {
                return null;
            }
        }

        LocalDateTime start() {
            return date.atStartOfDay().plusMinutes(slot.getStartTime());
        }

        LocalDateTime end() {
            return date.atStartOfDay().plusMinutes(slot.getEndTime());
        }

        /** Due lezioni si sovrappongono se i loro intervalli si intersecano; la fine è esclusa. */
        boolean overlaps(Lesson other) {
            return start().isBefore(other.end()) && other.start().isBefore(end());
        }
    }
}
