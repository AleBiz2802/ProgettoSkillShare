package it.unibo.exchange;

import it.unibo.adv.AdvArchiveInterface;
import it.unibo.adv.AdvInterface;
import it.unibo.adv.Advert;
import it.unibo.adv.TimeSlot;
import it.unibo.chat.ChatEvents;
import it.unibo.chat.ChatMessage;
import it.unibo.chat.ChatMessageRepository;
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
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Gestisce la creazione, il recupero e la modifica delle richieste di scambio.
 * <p>
 * Verifica che la richiesta rispetti le regole della user story e la salva tramite {@link ExchangeRequestRepository}.
 * </p>
 * <p>
 * Uno scambio è <i>concluso</i> quando la richiesta è {@link ExchangeRequestStatus#ACCEPTED} e la lezione, <br> cioè
 * data più fascia oraria della richiesta, è terminata: non esiste uno stato dedicato.
 * </p>
 */
public class ExchangeRequestManager {
    /**
     * Numero massimo di giorni dell'intervallo di {@link #findOccupiedDates}: copre le settimane di un mese del
     * calendario
     */
    static final int MAX_RANGE_DAYS = 62;
    private final ExchangeRequestRepository requests;
    /** Repository degli annunci */
    private final AdvInterface adverts;
    /** Archivio degli annunci, compresi quelli rimossi */
    private final AdvArchiveInterface advertArchive;
    /** Repository degli utenti */
    private final AuthenticationInterface users;
    /** Repository dei messaggi delle chat: salva il messaggio iniziale di ogni richiesta */
    private final ChatMessageRepository messages;
    private final TransactionRunner transactions;
    /** Avvisa gli utenti in attesa nelle chat */
    private final ChatEvents events;
    private final Clock clock; // Orologio per stabilire se una lezione è iniziata o conclusa

    /**
     * Costruisce un {@code ExchangeRequestManager} che usa l'orologio di sistema.
     */
    ExchangeRequestManager(ExchangeRequestRepository requests, AdvInterface adverts, AdvArchiveInterface advertArchive, AuthenticationInterface users, ChatMessageRepository messages, TransactionRunner transactions, ChatEvents events) {

        this(requests, adverts, advertArchive, users, messages, transactions, events, Clock.systemDefaultZone());
    }

    /**
     * Costruisce un {@code ExchangeRequestManager} con l'orologio indicato.
     */
    ExchangeRequestManager(ExchangeRequestRepository requests, AdvInterface adverts, AdvArchiveInterface advertArchive, AuthenticationInterface users, ChatMessageRepository messages, TransactionRunner transactions, ChatEvents events, Clock clock) {

        this.requests = requests;
        this.adverts = adverts;
        this.advertArchive = advertArchive;
        this.users = users;
        this.messages = messages;
        this.transactions = transactions;
        this.events = events;
        this.clock = clock;
    }

    private static int minuteOfDay(LocalDateTime time) {
        return time.getHour() * 60 + time.getMinute();
    }

    /** @return la data, o <br> {@code null} se è {@code null} o non è nel formato <i>ISO YYYY-MM-DD</i> */
    private static LocalDate parseDate(String date) {
        if (date == null) {
            return null;
        }
        try {
            return LocalDate.parse(date);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** @return le richieste, tra quelle indicate, la cui lezione si sovrappone a {@code lesson} */
    private static List<ExchangeRequest> overlapping(List<ExchangeRequest> accepted, Lesson lesson) {
        return accepted.stream().filter(request -> {
            Lesson other = request.getLesson();
            return other != null && lesson.overlaps(other);
        }).collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * Una richiesta è <i>OPEN</i> se lo scambio non è ancora concluso e si trova in uno stato modificabile
     * ({@link ExchangeRequestStatus#isEditable()}) oppure è {@link ExchangeRequestStatus#ACCEPTED}.
     * @param request la richiesta da verificare
     * @param now     l'istante rispetto a cui stabilire se la lezione è conclusa
     * @return {@code true} se la richiesta è aperta
     */
    public static boolean isOpen(ExchangeRequest request, LocalDateTime now) {
        ExchangeRequestStatus status = request.getStatus();
        if (status != null && status.isEditable()) {
            return true;
        }
        if (status != ExchangeRequestStatus.ACCEPTED) {
            return false;
        }
        Lesson lesson = request.getLesson();
        return lesson == null || !lesson.hasEnded(now.toLocalDate().toString(), minuteOfDay(now));
    }

    /**
     * Ricalcola le competenze offerte di una richiesta: senza tag in comune con la controprestazione registra
     * {@link UpdateReason#NO_COMMON_SKILLS}, altrimenti sostituisce le competenze offerte.
     * @param request         la richiesta, {@link ExchangeRequestStatus#WAITING} o
     *                        {@link ExchangeRequestStatus#INVALIDATED}
     * @param studentSkills   i tag del profilo dello <i>studente</i>
     * @param requestedSkills i tag della controprestazione dell'annuncio
     * @param at              l'istante dell'eventuale annullamento
     * @return {@code true} se la richiesta risulta annullata
     * @implNote Non salva la richiesta: se ne occupa il chiamante, nella sua transazione.
     * @see ExchangeRequestValidator#compatibleSkills(List, List)
     */
    public static boolean refreshOfferedSkills(ExchangeRequest request, List<Tag> studentSkills, List<Tag> requestedSkills, Date at) {
        List<Tag> offered = ExchangeRequestValidator.compatibleSkills(studentSkills, requestedSkills);
        if (offered.isEmpty()) {
            request.record(new ExchangeRequestUpdate(at, UpdateReason.NO_COMMON_SKILLS));
            return true;
        }
        request.setOfferedSkills(offered);
        return false;
    }

    /** @return l'istante d'inizio della lezione, nel fuso di {@link #clock} */
    private Date startOf(Lesson lesson) {
        LocalDateTime start = LocalDate.parse(lesson.getDate())
                .atStartOfDay()
                .plusMinutes(lesson.getSlot().getStartTime());
        return Date.from(start.atZone(clock.getZone()).toInstant());
    }

    /**
     * Crea e salva una richiesta di scambio per l'annuncio indicato.
     * @param request dati compilati dall'utente; identificativo, <i>studente</i>, <i>insegnante</i>, competenze offerte
     *                e stato sono ignorati
     * @param email   email dello <i>studente</i> richiedente
     * @return la richiesta salvata, con lo stato {@link ExchangeRequestStatus#WAITING} e i campi assegnati dal server
     * @throws AuthException            con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non
     *                                  esiste
     * @throws ExchangeRequestException con {@link ExchangeRequestError#INVALID_REQUEST} se la richiesta è {@code null},
     *                                  oppure con l'elenco di tutti gli errori di
     *                                  {@link ExchangeRequestValidator#validate(ExchangeRequest)} se non è conforme;
     *                                  <br> altrimenti con il primo errore riscontrato, nell'ordine:
     *                                  {@link ExchangeRequestError#ADVERT_NOT_AVAILABLE} (annuncio inesistente o
     *                                  dell'utente stesso), {@link ExchangeRequestError#TIME_SLOT_NOT_AVAILABLE},
     *                                  {@link ExchangeRequestError#INTEREST_SKILL_NOT_AVAILABLE},
     *                                  {@link ExchangeRequestError#LESSON_ALREADY_STARTED},
     *                                  {@link ExchangeRequestError#DATE_OCCUPIED},
     *                                  {@link ExchangeRequestError#NO_COMPATIBLE_SKILLS},
     *                                  {@link ExchangeRequestError#REQUEST_REJECTED} o
     *                                  {@link ExchangeRequestError#OPEN_REQUEST_EXISTS} (richieste già presenti
     *                                  dell'utente per l'annuncio)
     * @implNote Lettura dei dati, validazione e salvataggio avvengono nella stessa <b>transazione</b>: con la richiesta
     * rifiutata non viene modificato nulla. <br> Nella stessa transazione il messaggio iniziale si salva anche come
     * {@link ChatMessage} dello studente all'insegnante, inviato nell'istante della richiesta; dopo il commit studente
     * e insegnante sono avvisati con {@link ChatEvents#notifyUsers(String...)}. <br> Le sovrapposizioni con gli impegni
     * dello studente non impediscono l'invio: si rilevano con {@link #findOverlaps(String, TimeSlot, String)}.
     */
    public ExchangeRequest createRequest(ExchangeRequest request, String email) throws AuthException, ExchangeRequestException {
        ExchangeRequest saved = transactions.<ExchangeRequest,AuthException,ExchangeRequestException>call(() -> {
            User student = users.requireProfile(email);
            ExchangeRequest form = validateAndNormalize(request);
            Lesson lesson = Objects.requireNonNull(form.getLesson(), "Data già validata da ExchangeRequestValidator");
            Advert advert = requireAdvertOfAnotherUser(form.getAdvertId(), student);
            List<Tag> interests = requireBookableLesson(advert, lesson, form.getInterestedSkills());
            List<Tag> offered = requireCompatibleSkills(advert, student);
            requireNoBlockingRequest(advert.getId(), student.getUsername());

            ExchangeRequest created = new ExchangeRequest();
            created.setId(UUID.randomUUID().toString());
            created.setAdvertId(advert.getId());
            created.setStudentUsername(student.getUsername());
            created.setTeacherUsername(advert.getAuthor());
            created.setTimeSlot(lesson.getSlot());
            created.setLessonDate(lesson.getDate());
            created.setInterestedSkills(interests);
            created.setOfferedSkills(offered);
            created.setInitialMessage(form.getInitialMessage());

            created.record(new ExchangeRequestUpdate(new Date(clock.millis()), UpdateReason.SENT));
            requests.saveRequest(created);
            messages.saveMessage(new ChatMessage(UUID.randomUUID()
                    .toString(), created.getStudentUsername(), created.getTeacherUsername(), created.getInitialMessage(), created.getSentAt()));
            return created;
        });
        events.notifyUsers(saved.getStudentUsername(), saved.getTeacherUsername());
        return saved;
    }

    /**
     * Recupera una richiesta appartenente allo studente e verifica che si trovi in uno stato modificabile.
     */
    private ExchangeRequest requireEditableRequest(String requestId, User student) throws ExchangeRequestException {
        if (requestId == null || requestId.isBlank()) {
            throw new ExchangeRequestException(ExchangeRequestError.REQUEST_NOT_AVAILABLE);
        }
        ExchangeRequest request = requests.findRequestById(requestId);

        if (request == null || !Objects.equals(student.getUsername(), request.getStudentUsername())) {
            throw new ExchangeRequestException(ExchangeRequestError.REQUEST_NOT_AVAILABLE);
        }
        if (request.getStatus() == null || !request.getStatus().isEditable()) {
            throw new ExchangeRequestException(ExchangeRequestError.REQUEST_NOT_EDITABLE);
        }
        return request;
    }

    /**
     * Recupera una richiesta modificabile dello studente autenticato.
     * @param requestId identificativo della richiesta
     * @param email     email dello studente
     * @return la richiesta da modificare
     * @throws AuthException            se lo studente non è autenticato
     * @throws ExchangeRequestException se la richiesta non è disponibile o non è modificabile
     */
    public ExchangeRequest getRequestForEdit(String requestId, String email) throws AuthException, ExchangeRequestException {

        User student = users.requireProfile(email);
        return requireEditableRequest(requestId, student);
    }

    /**
     * Modifica una richiesta di scambio dello studente autenticato. Della richiesta indicata si usano soltanto fascia
     * oraria, data e competenze di interesse: gli altri campi sono ignorati. Dopo una modifica valida, la richiesta
     * torna nello stato WAITING.
     * @param requestId identificativo della richiesta da modificare
     * @param request   la richiesta con i nuovi valori
     * @param email     email dello studente
     * @return la richiesta aggiornata
     * @throws AuthException            se lo studente non è autenticato
     * @throws ExchangeRequestException con {@link ExchangeRequestError#REQUEST_NOT_AVAILABLE} o
     *                                  {@link ExchangeRequestError#REQUEST_NOT_EDITABLE} se la richiesta da modificare
     *                                  non è dello studente o non è modificabile, oppure con
     *                                  {@link ExchangeRequestError#INVALID_REQUEST} se {@code request} è {@code null};
     *                                  <br> altrimenti con gli errori di
     *                                  {@link ExchangeRequestValidator#validate(ExchangeRequest)} o con il primo errore
     *                                  riscontrato, nell'ordine di {@link #createRequest(ExchangeRequest, String)} per
     *                                  la lezione
     * @implNote Aggiorna la richiesta letta, senza crearne una nuova: i campi non modificabili, compresi gli
     * aggiornamenti già registrati, restano quelli salvati. <br> Registra l'aggiornamento
     * {@link UpdateReason#MODIFIED}, anche se la richiesta era già in attesa. Lettura, validazione e salvataggio
     * avvengono nella stessa <b>transazione</b>.
     */
    public ExchangeRequest updateRequest(String requestId, ExchangeRequest request, String email) throws AuthException, ExchangeRequestException {
        return transactions.<ExchangeRequest,AuthException,ExchangeRequestException>call(() -> {
            User student = users.requireProfile(email);
            ExchangeRequest stored = requireEditableRequest(requestId, student);
            if (request == null) {
                throw new ExchangeRequestException(ExchangeRequestError.INVALID_REQUEST);
            }
            stored.setTimeSlot(request.getTimeSlot());
            stored.setLessonDate(request.getLessonDate());
            stored.setInterestedSkills(request.getInterestedSkills());

            ExchangeRequest form = validateAndNormalize(stored);
            Lesson lesson = Objects.requireNonNull(form.getLesson(), "Data già validata da ExchangeRequestValidator");
            Advert advert = requireAdvertOfAnotherUser(form.getAdvertId(), student);
            List<Tag> interests = requireBookableLesson(advert, lesson, form.getInterestedSkills());

            stored.setTimeSlot(lesson.getSlot());
            stored.setLessonDate(lesson.getDate());
            stored.setInterestedSkills(interests);
            stored.record(new ExchangeRequestUpdate(new Date(clock.millis()), UpdateReason.MODIFIED));

            requests.updateRequest(stored);
            return stored;
        });
    }

    /** Invalida le richieste {@link ExchangeRequestStatus#WAITING} la cui lezione è già iniziata */
    public void invalidateStartedLessons() {
        transactions.<Void,RuntimeException,RuntimeException>call(() -> {
            for (ExchangeRequest request : requests.findRequestsByStatus(ExchangeRequestStatus.WAITING)) {
                Lesson lesson = request.getLesson();
                if (lesson != null && hasStarted(lesson)) {
                    request.record(new ExchangeRequestUpdate(startOf(lesson), UpdateReason.LESSON_STARTED));
                    requests.updateRequest(request);
                }
            }
            return null;
        });
    }

    /**
     * Accetta una richiesta in attesa destinata all'insegnante autenticato. L'eventuale invalidazione per lezione già
     * iniziata o per sovrapposizione viene confermata prima di notificare l'errore.
     * @implNote Se la lezione è iniziata registra {@link UpdateReason#LESSON_STARTED} all'istante d'inizio della
     * lezione e dopo il commit lancia {@link ExchangeRequestError#LESSON_ALREADY_STARTED}. <br> Dopo
     * {@link UpdateReason#ACCEPTED}, le altre richieste in attesa dell'insegnante e dello studente, in qualunque ruolo,
     * con la lezione sovrapposta sono invalidate allo stesso istante.
     */
    public ExchangeRequest accept(String requestId, String email) throws AuthException, ExchangeRequestException {
        AcceptanceResult result = transactions.<AcceptanceResult,AuthException,ExchangeRequestException>call(() -> {
            User teacher = users.requireProfile(email);
            ExchangeRequest request = requests.findRequestById(requestId);

            if (request == null || !Objects.equals(teacher.getUsername(), request.getTeacherUsername())) {
                throw new ExchangeRequestException(ExchangeRequestError.REQUEST_NOT_AVAILABLE);
            }
            if (request.getStatus() == ExchangeRequestStatus.INVALIDATED) {
                throw new ExchangeRequestException(ExchangeRequestError.REQUEST_INVALIDATED);
            }
            if (request.getStatus() != ExchangeRequestStatus.WAITING) {
                throw new ExchangeRequestException(ExchangeRequestError.REQUEST_NOT_AVAILABLE);
            }

            Lesson lesson = request.getLesson();
            if (lesson == null) {
                throw new ExchangeRequestException(ExchangeRequestError.INVALID_LESSON_DATE);
            }
            Date at = new Date(clock.millis());
            ExchangeRequestError conflict = null;
            UpdateReason reason = UpdateReason.ACCEPTED;

            if (hasStarted(lesson)) {
                conflict = ExchangeRequestError.LESSON_ALREADY_STARTED;
                reason = UpdateReason.LESSON_STARTED;
                at = startOf(lesson);
            } else if (!acceptedOverlapping(request.getTeacherUsername(), lesson).isEmpty()) {
                conflict = ExchangeRequestError.TEACHER_BUSY;
                reason = UpdateReason.TEACHER_BUSY;
            } else if (!acceptedOverlapping(request.getStudentUsername(), lesson).isEmpty()) {
                conflict = ExchangeRequestError.STUDENT_BUSY;
                reason = UpdateReason.STUDENT_BUSY;
            }
            request.record(new ExchangeRequestUpdate(at, reason));
            requests.updateRequest(request);

            if (reason == UpdateReason.ACCEPTED) {
                invalidateOverlappingWaiting(request, lesson, at);
            }
            return new AcceptanceResult(request, conflict);
        });

        if (result.conflict() != null) {
            throw new ExchangeRequestException(result.conflict());
        }
        return result.request();
    }

    /**
     * Invalida le altre richieste {@link ExchangeRequestStatus#WAITING}, per qualunque ruolo, le cui lezioni si
     * sovrappongono a quella accettata.
     * @param accepted la richiesta appena accettata
     * @param lesson   la lezione della richiesta accettata
     * @param at       l'istante dell'invalidazione, pari a quello dell'accettazione
     * @implNote Una richiesta fra i due utenti compare in entrambe le letture: la seconda volta è già
     * {@link ExchangeRequestStatus#INVALIDATED} e viene saltata, come la richiesta accettata.
     */
    private void invalidateOverlappingWaiting(ExchangeRequest accepted, Lesson lesson, Date at) {
        for (String username : List.of(accepted.getTeacherUsername(), accepted.getStudentUsername())) {
            for (ExchangeRequest other : requests.findRequestsByUser(username)) {
                Lesson otherLesson = other.getLesson();
                if (other.getStatus() == ExchangeRequestStatus.WAITING && otherLesson != null && lesson.overlaps(otherLesson)) {

                    boolean teacherBusy = Objects.equals(other.getTeacherUsername(), accepted.getTeacherUsername())
                                        || Objects.equals(other.getTeacherUsername(), accepted.getStudentUsername());

                    other.record(new ExchangeRequestUpdate(at, teacherBusy ? UpdateReason.TEACHER_BUSY : UpdateReason.STUDENT_BUSY));
                    requests.updateRequest(other);
                }
            }
        }
    }

    /** Rifiuta una richiesta aperta destinata all'insegnante autenticato */
    public ExchangeRequest reject(String requestId, String email) throws AuthException, ExchangeRequestException {
        return closePendingRequest(requestId, email, ExchangeRequest::getTeacherUsername, UpdateReason.REJECTED);
    }

    /** Ritira una richiesta aperta dello studente autenticato */
    public ExchangeRequest retreat(String requestId, String email) throws AuthException, ExchangeRequestException {
        return closePendingRequest(requestId, email, ExchangeRequest::getStudentUsername, UpdateReason.RETREATED);
    }

    /** Chiude una richiesta in attesa o invalidata, verificando l'autorizzazione dell'utente nella stessa transazione. */
    private ExchangeRequest closePendingRequest(String requestId, String email, Function<ExchangeRequest,String> ownerUsername, UpdateReason reason) throws AuthException, ExchangeRequestException {

        return transactions.<ExchangeRequest,AuthException,ExchangeRequestException>call(() -> {
            User user = users.requireProfile(email);

            if (requestId == null || requestId.isBlank()) {
                throw new ExchangeRequestException(ExchangeRequestError.REQUEST_NOT_AVAILABLE);
            }
            ExchangeRequest request = requests.findRequestById(requestId);

            if (request == null || !Objects.equals(user.getUsername(), ownerUsername.apply(request))
                || request.getStatus() == null || !request.getStatus().isEditable())
            {
                throw new ExchangeRequestException(ExchangeRequestError.REQUEST_NOT_AVAILABLE);
            }
            request.record(new ExchangeRequestUpdate(new Date(clock.millis()), reason));
            requests.updateRequest(request);
            return request;
        });
    }

    /** Verifica che l'annuncio esista e che il suo autore sia un altro utente. */
    private Advert requireAdvertOfAnotherUser(String advertId, User student) throws ExchangeRequestException {
        Advert advert = adverts.searchAdvertById(advertId);
        if (advert == null || Objects.equals(advert.getAuthor(), student.getUsername())) {
            throw new ExchangeRequestException(ExchangeRequestError.ADVERT_NOT_AVAILABLE);
        }
        return advert;
    }

    /**
     * Verifica che la fascia oraria sia disponibile nell'annuncio.
     * @throws ExchangeRequestException con {@link ExchangeRequestError#TIME_SLOT_NOT_AVAILABLE} se la fascia non è tra
     *                                  quelle dell'annuncio
     */
    private void requireAvailableSlot(Advert advert, TimeSlot slot) throws ExchangeRequestException {
        if (!advert.getAvailability().contains(slot)) {
            throw new ExchangeRequestException(ExchangeRequestError.TIME_SLOT_NOT_AVAILABLE);
        }
    }

    /**
     * @throws ExchangeRequestException con {@link ExchangeRequestError#LESSON_ALREADY_STARTED} se la lezione è già
     *                                  iniziata
     */
    private void requireNotStarted(Lesson lesson) throws ExchangeRequestException {
        if (hasStarted(lesson)) {
            throw new ExchangeRequestException(ExchangeRequestError.LESSON_ALREADY_STARTED);
        }
    }

    /** @return {@code true} se la lezione è iniziata secondo {@link #clock} */
    private boolean hasStarted(Lesson lesson) {
        LocalDateTime now = LocalDateTime.now(clock);
        return lesson.hasStarted(now.toLocalDate().toString(), minuteOfDay(now));
    }

    /**
     * Verifica che l'insegnante non abbia scambi accettati sovrapposti alla lezione.
     * @throws ExchangeRequestException con {@link ExchangeRequestError#DATE_OCCUPIED} se l'insegnante ha scambi
     *                                  accettati sovrapposti alla lezione
     */
    private void requireTeacherAvailable(String teacherUsername, Lesson lesson) throws ExchangeRequestException {
        if (!acceptedOverlapping(teacherUsername, lesson).isEmpty()) {
            throw new ExchangeRequestException(ExchangeRequestError.DATE_OCCUPIED);
        }
    }

    /**
     * Verifica che la lezione dell'annuncio si possa prenotare, con i controlli comuni a creazione e modifica di una
     * richiesta.
     * @param advert    l'annuncio della richiesta
     * @param lesson    la lezione richiesta
     * @param interests le competenze di interesse, già normalizzate
     * @return le competenze di interesse, senza duplicati e con i nomi usati nell'annuncio
     * @throws ExchangeRequestException con il primo errore riscontrato, nell'ordine:
     *                                  {@link ExchangeRequestError#TIME_SLOT_NOT_AVAILABLE},
     *                                  {@link ExchangeRequestError#INTEREST_SKILL_NOT_AVAILABLE},
     *                                  {@link ExchangeRequestError#LESSON_ALREADY_STARTED},
     *                                  {@link ExchangeRequestError#DATE_OCCUPIED}
     */
    private List<Tag> requireBookableLesson(Advert advert, Lesson lesson, List<Tag> interests) throws ExchangeRequestException {
        requireAvailableSlot(advert, lesson.getSlot());
        List<Tag> taught = requireTaughtInterests(advert, interests);
        requireNotStarted(lesson);
        requireTeacherAvailable(advert.getAuthor(), lesson);
        return taught;
    }

    /**
     * Restituisce gli scambi accettati dello <i>studente</i> che si sovrappongono a una lezione.
     * @param email      email dello <i>studente</i> richiedente
     * @param slot       fascia oraria della lezione
     * @param lessonDate data della lezione, nel formato ISO YYYY-MM-DD
     * @return gli scambi accettati, come <i>studente</i> o come <i>insegnante</i>, che si sovrappongono alla lezione;
     * <br> lista
     * vuota se non ce ne sono
     * @throws AuthException            con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non
     *                                  esiste
     * @throws ExchangeRequestException con gli errori di
     *                                  {@link ExchangeRequestValidator#validateLesson(TimeSlot, String)} se fascia e
     *                                  data non identificano una lezione
     */
    public List<ExchangeRequest> findOverlaps(String email, TimeSlot slot, String lessonDate) throws AuthException, ExchangeRequestException {
        User student = users.requireProfile(email);
        List<ExchangeRequestError> errors = ExchangeRequestValidator.validateLesson(slot, lessonDate);
        if (!errors.isEmpty()) {
            throw new ExchangeRequestException(errors);
        }
        return acceptedOverlapping(student.getUsername(), Objects.requireNonNull(Lesson.parse(slot, lessonDate), "Data già validata da " + ExchangeRequestValidator.class.getSimpleName()));
    }

    /**
     * Restituisce le date in cui l'<i>insegnante</i> di un annuncio è occupato per una fascia dell'annuncio.
     * <p>
     * Una data è occupata se l'<i>insegnante</i> ha uno scambio accettato, in qualunque ruolo, che si sovrappone alla
     * lezione della fascia in quella data: <br> sono le date per cui {@link #createRequest(ExchangeRequest, String)}
     * fallirebbe con {@link ExchangeRequestError#DATE_OCCUPIED}.
     * </p>
     * @param email    email dello <i>studente</i>.
     * @param advertId identificativo dell'annuncio
     * @param slot     fascia oraria dell'annuncio
     * @param fromDate prima data da controllare, inclusa, nel formato ISO YYYY-MM-DD
     * @param toDate   ultima data da controllare, inclusa, nel formato ISO YYYY-MM-DD
     * @return le date occupate che cadono nel giorno della fascia, in ordine cronologico, nel formato ISO YYYY-MM-DD;
     * <br> lista vuota se non ce ne sono
     * @throws AuthException            <br> con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o
     *                                  l'utente non esiste. <br>
     * @throws ExchangeRequestException <ul>
     *                                  <li> con {@link ExchangeRequestError#ADVERT_NOT_AVAILABLE} se l'annuncio non esiste o
     *                                  è dell'utente stesso;  </li>
     *                                  <li> {@link ExchangeRequestError#TIME_SLOT_MISSING} se la
     *                                  * fascia manca;</li>
     *                                  <li> {@link ExchangeRequestError#TIME_SLOT_NOT_AVAILABLE} se la fascia
     *                                  * non è tra quelle dell'annuncio,</li>
     *                                  <li> {@link ExchangeRequestError#INVALID_REQUEST} se
     *                                  * le date non sono valide, sono invertite o l'intervallo supera
     *                                  </ul>
     */
    public List<String> findOccupiedDates(String email, String advertId, TimeSlot slot, String fromDate, String toDate) throws AuthException, ExchangeRequestException {
        User student = users.requireProfile(email);
        Advert advert = requireAdvertOfAnotherUser(advertId, student);
        if (slot == null || slot.getDay() == null) {
            throw new ExchangeRequestException(ExchangeRequestError.TIME_SLOT_MISSING);
        }
        requireAvailableSlot(advert, slot);
        LocalDate from = parseDate(fromDate);
        LocalDate to = parseDate(toDate);
        if (from == null || to == null || to.isBefore(from) || ChronoUnit.DAYS.between(from, to) >= MAX_RANGE_DAYS) {
            throw new ExchangeRequestException(ExchangeRequestError.INVALID_REQUEST);
        }
        List<ExchangeRequest> accepted = requests.findAcceptedRequestsByUser(advert.getAuthor());
        List<String> occupied = new ArrayList<>();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            Lesson lesson = Lesson.parse(slot, date.toString());
            if (lesson != null && !overlapping(accepted, lesson).isEmpty()) {
                occupied.add(lesson.getDate());
            }
        }
        return occupied;
    }

    /**
     * Restituisce la richiesta dello <i>studente</i> che gli impedisce di inviarne un'altra per un annuncio, con le
     * stesse regole di {@link #createRequest(ExchangeRequest, String)}.
     * <p>
     * Impedisce l'invio una richiesta {@link ExchangeRequestStatus#REJECTED} o una aperta; richieste ritirate,
     * annullate e scambi conclusi non impediscono nulla.
     * </p>
     * @param email    email dello <i>studente</i>
     * @param advertId identificativo dell'annuncio
     * @return la richiesta rifiutata o aperta dello studente per l'annuncio, di cui
     * {@link ExchangeRequestError#blockedBy(ExchangeRequest)} dà l'errore; <br> {@code null} se non ce ne sono
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non esiste
     * @implNote Lettura sola, senza transazione. L'annuncio non viene letto: senza richieste per quell'id, anche se non
     * esiste, il risultato è {@code null}.
     * @see #isOpen(ExchangeRequest, LocalDateTime)
     */
    public ExchangeRequest findBlockingRequest(String email, String advertId) throws AuthException {
        return blockingRequestOf(advertId, users.requireProfile(email).getUsername());
    }

    /**
     * Restituisce tutte le richieste ricevute dall'insegnante autenticato, indipendentemente dal loro stato.
     * @param email email dell'insegnante
     * @return le richieste ricevute con il titolo degli annunci associati
     * @throws AuthException se l'utente non è autenticato
     */
    public List<ReceivedExchangeRequest> getReceivedRequests(String email) throws AuthException {

        String username = users.requireProfile(email).getUsername();

        List<ReceivedExchangeRequest> received = new ArrayList<>();

        for (ExchangeRequest request : requests.findRequestsByUser(username)) {

            if (!username.equals(request.getTeacherUsername())) {
                continue;
            }

            Advert advert = advertArchive.searchAnyAdvertById(request.getAdvertId());

            String title = advert == null ? null : advert.getTitle();

            received.add(new ReceivedExchangeRequest(request, title));
        }

        return received;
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
            Tag taught = TagValidator.findEquivalent(advert.getTaughtSkills(), interest.getName());
            if (taught == null) {
                throw new ExchangeRequestException(ExchangeRequestError.INTEREST_SKILL_NOT_AVAILABLE);
            }
            if (TagValidator.findEquivalent(selected, taught.getName()) == null) {
                selected.add(new Tag(taught.getName()));
            }
        }
        return selected;
    }

    /**
     * Determina le competenze dello <i>studente</i> comprese nella controprestazione dell'annuncio.
     * @return le <b>competenze offerte</b>, senza duplicati e con i nomi usati nel profilo
     * @throws ExchangeRequestException con {@link ExchangeRequestError#NO_COMPATIBLE_SKILLS} se non ce ne sono
     */
    private List<Tag> requireCompatibleSkills(Advert advert, User applicant) throws ExchangeRequestException {
        List<Tag> offered = ExchangeRequestValidator.compatibleSkills(applicant.getTag(), advert.getRequestedSkills());
        if (offered.isEmpty()) {
            throw new ExchangeRequestException(ExchangeRequestError.NO_COMPATIBLE_SKILLS);
        }
        return offered;
    }

    /**
     * Applica le regole sulle richieste già presenti dell'utente per l'annuncio:
     * <p>
     * Una richiesta {@link ExchangeRequestStatus#REJECTED} chiude l'annuncio all'utente, <br> una <i>aperta</i>
     * impedisce di inviarne un'altra;
     * </p>
     * <p>Richieste {@link ExchangeRequestStatus#RETREATED}, {@link ExchangeRequestStatus#CANCELLED} e scambi conclusi
     * non impediscono nulla.</p>
     * @see #isOpen(ExchangeRequest, LocalDateTime)
     */
    private void requireNoBlockingRequest(String advertId, String studentUsername) throws ExchangeRequestException {
        ExchangeRequest blocking = blockingRequestOf(advertId, studentUsername);
        if (blocking != null) {
            throw new ExchangeRequestException(ExchangeRequestError.blockedBy(blocking));
        }
    }

    /**
     * @return la prima richiesta dello <i>studente</i> per l'annuncio che gli impedisce di inviarne un'altra, cioè
     * {@link ExchangeRequestStatus#REJECTED} o <i>aperta</i>; <br> {@code null} se non ce ne sono
     */
    private ExchangeRequest blockingRequestOf(String advertId, String studentUsername) {
        LocalDateTime now = LocalDateTime.now(clock);
        for (ExchangeRequest existing : requests.findRequestsByAdvertId(advertId)) {
            if (Objects.equals(studentUsername, existing.getStudentUsername()) && (existing.getStatus() == ExchangeRequestStatus.REJECTED || isOpen(existing, now))) {
                return existing;
            }
        }
        return null;
    }

    /**
     * Restituisce le richieste {@link ExchangeRequestStatus#ACCEPTED} dell'utente che si sovrappongono a una lezione.
     * @param username l'username dell'utente
     * @param lesson   la lezione da verificare
     * @return la lista delle richieste accettate che si sovrappongono alla lezione
     */
    private List<ExchangeRequest> acceptedOverlapping(String username, Lesson lesson) {
        return overlapping(requests.findAcceptedRequestsByUser(username), lesson);
    }

    private record AcceptanceResult(ExchangeRequest request, ExchangeRequestError conflict) {
    }
}
