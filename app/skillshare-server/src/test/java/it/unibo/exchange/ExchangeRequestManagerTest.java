package it.unibo.exchange;

import it.unibo.adv.AdvRepository;
import it.unibo.adv.Advert;
import it.unibo.adv.TimeSlot;
import it.unibo.adv.Weekday;
import it.unibo.chat.ChatEvents;
import it.unibo.chat.ChatMessage;
import it.unibo.chat.ChatMessageRepository;
import it.unibo.database.CollectionName;
import it.unibo.database.DatabaseCore;
import it.unibo.database.DatabaseTransactionRunner;
import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import it.unibo.profile.StoredUser;
import it.unibo.profile.User;
import it.unibo.profile.UserRepository;
import it.unibo.skill.Tag;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static it.unibo.exchange.ExchangeRequestStatus.ACCEPTED;
import static it.unibo.exchange.ExchangeRequestStatus.WAITING;
import static it.unibo.exchange.ExchangeRequestStatus.INVALIDATED;
import static it.unibo.exchange.ExchangeRequestStatus.REJECTED;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ExchangeRequestManagerTest {
    private static final String STUDENT_MAIL = "studente@b.it";
    private static final String STUDENT = "studente";
    private static final String TEACHER_MAIL = "docente@b.it";
    private static final String TEACHER = "docente";
    private static final String OTHER = "altro";
    private static final String ADVERT_ID = "advert-1";
    private static final String OTHER_ADVERT_ID = "advert-2";

    // Il 7 e il 14 dicembre 2026 sono lunedì; il 23 novembre è un lunedì passato; l'8 dicembre è martedì
    private static final String LESSON_DATE = "2026-12-07";
    private static final String LATER_DATE = "2026-12-14";
    private static final String CONCLUDED_DATE = "2026-11-23";
    private static final String TUESDAY = "2026-12-08";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 10, 0);   // martedì
    private static final TimeSlot SLOT = new TimeSlot(Weekday.MONDAY, 15 * 60, 18 * 60);
    private static final TimeSlot OVERLAPPING_SLOT = new TimeSlot(Weekday.MONDAY, 17 * 60, 19 * 60);
    private static final Date LESSON_START = Date.from(LocalDateTime.of(2026, 12, 7, 15, 0).toInstant(ZoneOffset.UTC));
    /** Campi di ExchangeRequest che updateRequest modifica: tutti gli altri devono restare quelli salvati */
    private static final Set<String> CHANGED_BY_UPDATE = Set.of("timeSlot", "lessonDate", "interestedSkills", "updates");
    private static final Date NOW_DATE = Date.from(NOW.toInstant(ZoneOffset.UTC));
    private static final Date EXISTING_AT = new Date(1000);

    private ExchangeRequestRepository requests;
    private AdvRepository adverts;
    private UserRepository users;
    private ChatMessageRepository messages;
    private ChatEvents events;
    private ExchangeRequestManager manager;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        requests = new ExchangeRequestRepository();
        adverts = new AdvRepository();
        users = new UserRepository();
        messages = new ChatMessageRepository();
        events = mock(ChatEvents.class);
        manager = managerAt(NOW);
        registerUser(TEACHER_MAIL, TEACHER, "Matematica", "Fisica");
        registerUser(STUDENT_MAIL, STUDENT, "Cucina", "Chitarra");
        adverts.saveAdvert(advert());
        DatabaseCore.commit();  // I repository non fanno commit: la base di partenza va confermata qui
    }
    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    static Stream<ExchangeRequestStatus> openStatus() {
        return Stream.of(WAITING, INVALIDATED, ACCEPTED);
    }
    private ExchangeRequestManager managerAt(LocalDateTime now) {
        return managerWith(Clock.fixed(now.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }
    private ExchangeRequestManager managerWith(Clock clock) {
        return new ExchangeRequestManager(requests, adverts, adverts, users, messages, new DatabaseTransactionRunner(), events, clock);
    }
    private void registerUser(String mail, String username, String... tagNames) {
        User profile = new User(mail);
        profile.setUsername(username);
        users.save(new StoredUser(profile, "pwdHash"));

        List<Tag> tags = new ArrayList<>();
        for (String tagName : tagNames) {
            tags.add(new Tag(tagName));
        }
        users.updateProfile(mail, "", tags);
    }
    private static Advert advert() {
        Advert advert = new Advert();
        advert.setId(ADVERT_ID);
        advert.setAuthor(TEACHER);
        advert.setTitle("Ripetizioni");
        advert.setTaughtSkills(List.of(new Tag("Matematica"), new Tag("Fisica")));
        advert.setRequestedSkills(List.of(new Tag("Cucina"), new Tag("Giardinaggio")));
        advert.setAvailability(List.of(SLOT));
        return advert;
    }
    private static ExchangeRequest validRequest() {
        ExchangeRequest request = new ExchangeRequest();
        request.setAdvertId(ADVERT_ID);
        request.setTimeSlot(SLOT);
        request.setLessonDate(LESSON_DATE);
        request.setInterestedSkills(List.of(new Tag("Matematica"), new Tag("Fisica")));
        request.setInitialMessage("Ciao, vorrei imparare");
        return request;
    }
    private static UpdateReason reasonFor(ExchangeRequestStatus status) {
        return Arrays.stream(UpdateReason.values())
                .filter(reason -> reason.getStatus() == status)
                .findFirst()
                .orElseThrow();
    }
    private static List<ExchangeRequestStatus> statusesWithReason() {
        return Arrays.stream(UpdateReason.values()).map(UpdateReason::getStatus).distinct().toList();
    }
    private static List<UpdateReason> reasons(ExchangeRequest request) {
        return request.getUpdates().stream().map(ExchangeRequestUpdate::getReason).toList();
    }
    private static ExchangeRequestUpdate lastUpdate(ExchangeRequest request) {
        return request.getUpdates().get(request.getUpdates().size() - 1);
    }

    private static ExchangeRequest existing(String student, String teacher, String advertId, ExchangeRequestStatus status, TimeSlot slot, String date) {
        ExchangeRequest request = new ExchangeRequest();
        request.setId(student + "-" + teacher + "-" + advertId + "-" + status + "-" + date);
        request.setAdvertId(advertId);
        request.setStudentUsername(student);
        request.setTeacherUsername(teacher);
        request.setTimeSlot(slot);
        request.setLessonDate(date);
        request.record(new ExchangeRequestUpdate(EXISTING_AT, reasonFor(status)));
        return request;
    }
    // Il manager può annullare la transazione: le richieste di partenza vanno confermate prima
    private void commit(ExchangeRequest request) {
        requests.saveRequest(request);
        DatabaseCore.commit();
    }
    private static Set<String> storedIds() {
        ConcurrentMap<String,ExchangeRequest> all = DatabaseCore.collection(CollectionName.EXCHANGE_REQUESTS);
        return new HashSet<>(all.keySet());
    }
    private void assertRejected(ExchangeRequestError expected, ExchangeRequest request) {
        assertRejectedFor(STUDENT_MAIL, request, expected);
    }
    // La richiesta è rifiutata con esattamente questi errori, nell'ordine, e il database non cambia
    private void assertRejectedFor(String email, ExchangeRequest request, ExchangeRequestError... expected) {
        Set<String> before = storedIds();
        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.createRequest(request, email));

        assertEquals(List.of(expected), thrown.getErrors());
        assertEquals(before, storedIds());
    }
    // La richiesta dello studente viene accettata e salvata
    private void assertCreated(ExchangeRequest request) throws Exception {
        ExchangeRequest created = manager.createRequest(request, STUDENT_MAIL);
        assertNotNull(requests.findRequestById(created.getId()));
    }
    private static List<String> names(List<Tag> tags) {
        return tags.stream().map(Tag::getName).toList();
    }
    private ExchangeRequest editableRequest(ExchangeRequestStatus status) {
        ExchangeRequest request = existing(STUDENT, TEACHER, ADVERT_ID, status, new TimeSlot(Weekday.MONDAY, 10 * 60, 12 * 60), LESSON_DATE);

        request.setInterestedSkills(List.of(new Tag("Matematica")));
        request.setOfferedSkills(List.of(new Tag("Cucina")));
        request.setInitialMessage("Ciao, vorrei imparare");

        commit(request);

        return request;
    }
    private static void assertSameRequestData(ExchangeRequest expected, ExchangeRequest actual) {

        assertNotNull(actual);

        assertEquals(expected.getId(), actual.getId());
        assertEquals(expected.getAdvertId(), actual.getAdvertId());
        assertEquals(expected.getStudentUsername(), actual.getStudentUsername());
        assertEquals(expected.getTeacherUsername(), actual.getTeacherUsername());
        assertEquals(expected.getTimeSlot(), actual.getTimeSlot());
        assertEquals(expected.getLessonDate(), actual.getLessonDate());
        assertEquals(names(expected.getInterestedSkills()), names(actual.getInterestedSkills()));
        assertEquals(names(expected.getOfferedSkills()), names(actual.getOfferedSkills()));
        assertEquals(expected.getInitialMessage(), actual.getInitialMessage());
        assertEquals(expected.getStatus(), actual.getStatus());
    }
    private static ExchangeRequest form(TimeSlot slot, String date, List<Tag> interests) {
        ExchangeRequest form = new ExchangeRequest();
        form.setTimeSlot(slot);
        form.setLessonDate(date);
        form.setInterestedSkills(interests);
        return form;
    }
    private void assertUpdateRejected(ExchangeRequest original, TimeSlot slot, String date, List<Tag> interests, ExchangeRequestError... expected) {
        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.updateRequest(original.getId(), form(slot, date, interests), STUDENT_MAIL));

        assertEquals(List.of(expected), thrown.getErrors());
        assertSameRequestData(original, requests.findRequestById(original.getId()));
    }
    private static Object comparable(Object value) {
        if (value instanceof List<?> list) {
            return list.stream().map(item -> item instanceof Tag tag ? tag.getName() : item).toList();
        }
        return value;
    }

    @Test
    void createRequest_validRequest_savesPendingRequestWithServerAssignedData() throws Exception {
        ExchangeRequest created = manager.createRequest(validRequest(), STUDENT_MAIL);
        ExchangeRequest stored = requests.findRequestById(created.getId());

        assertNotNull(stored);
        assertEquals(WAITING, stored.getStatus());
        assertEquals(ADVERT_ID, stored.getAdvertId());
        assertEquals(STUDENT, stored.getStudentUsername());
        assertEquals(TEACHER, stored.getTeacherUsername());
        assertEquals(SLOT, stored.getTimeSlot());
        assertEquals(LESSON_DATE, stored.getLessonDate());
        assertEquals(List.of("Matematica", "Fisica"), names(stored.getInterestedSkills()));
        assertEquals("Ciao, vorrei imparare", stored.getInitialMessage());
    }
    @Test
    void createRequest_validRequest_recordsSentUpdateAtClockInstant() throws Exception {
        ExchangeRequest created = manager.createRequest(validRequest(), STUDENT_MAIL);
        ExchangeRequest stored = requests.findRequestById(created.getId());

        assertEquals(List.of(UpdateReason.SENT), reasons(stored));
        ExchangeRequestUpdate update = lastUpdate(stored);
        assertEquals(NOW_DATE, update.getAt());
        assertEquals(UpdateAuthor.STUDENT, update.getAuthor());
        assertEquals(WAITING, update.getStatus());
        assertEquals(NOW_DATE, stored.getSentAt());
        assertEquals(NOW_DATE, stored.getUpdatedAt());
    }
    @Test
    void createRequest_validRequest_isCommitted() throws Exception {
        ExchangeRequest created = manager.createRequest(validRequest(), STUDENT_MAIL);
        DatabaseCore.getDB().rollback();
        assertNotNull(requests.findRequestById(created.getId()));
    }
    @Test
    void createRequest_validRequest_savesInitialMessageAsStudentChatMessage() throws Exception {
        ExchangeRequest created = manager.createRequest(validRequest(), STUDENT_MAIL);
        List<ChatMessage> saved = messages.findMessagesBetween(STUDENT, TEACHER);

        assertEquals(1, saved.size());

        assertEquals(STUDENT, saved.get(0).getSenderUsername());
        assertEquals(TEACHER, saved.get(0).getRecipientUsername());

        assertEquals("Ciao, vorrei imparare", saved.get(0).getText());
        assertEquals(created.getSentAt(), saved.get(0).getSentAt());
    }
    @Test
    void createRequest_validRequest_notifiesStudentAndTeacher() throws Exception {
        manager.createRequest(validRequest(), STUDENT_MAIL);
        verify(events).notifyUsers(STUDENT, TEACHER);
    }
    @Test
    void createRequest_fieldsAssignedByClient_areIgnored() throws Exception {
        ExchangeRequest request = validRequest();
        request.setId("client-id");
        request.setStudentUsername(OTHER);
        request.setTeacherUsername(OTHER);
        request.setOfferedSkills(List.of(new Tag("Chitarra")));
        request.record(new ExchangeRequestUpdate(EXISTING_AT, UpdateReason.ACCEPTED));
        ExchangeRequest created = manager.createRequest(request, STUDENT_MAIL);

        assertNotEquals("client-id", created.getId());
        assertNull(requests.findRequestById("client-id"));
        ExchangeRequest stored = requests.findRequestById(created.getId());
        assertEquals(STUDENT, stored.getStudentUsername());
        assertEquals(TEACHER, stored.getTeacherUsername());
        assertEquals(List.of("Cucina"), names(stored.getOfferedSkills()));
        assertEquals(WAITING, stored.getStatus());
        assertEquals(List.of(UpdateReason.SENT), reasons(stored));
    }
    @Test
    void createRequest_interestedSkillsWithDifferentCaseAndDuplicates_storesAdvertNamesOnce() throws Exception {
        ExchangeRequest request = validRequest();
        request.setInterestedSkills(List.of(new Tag(" matematica "), new Tag("MATEMATICA")));
        ExchangeRequest created = manager.createRequest(request, STUDENT_MAIL);
        assertEquals(List.of("Matematica"), names(created.getInterestedSkills()));
    }
    @Test
    void createRequest_lessonLaterToday_savesRequest() throws Exception {
        manager = managerAt(LocalDateTime.of(2026, 12, 7, 14, 59));
        assertCreated(validRequest());
    }
    @Test
    void createRequest_unknownUser_throwsNotAuthenticatedAndSavesNothing() {
        Set<String> before = storedIds();

        AuthException thrown = assertThrows(AuthException.class, () -> manager.createRequest(validRequest(), "sconosciuto@b.it"));

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
        assertEquals(before, storedIds());
    }
    @Test
    void createRequest_nullRequest_throwsInvalidRequest() {
        assertRejected(ExchangeRequestError.INVALID_REQUEST, null);
    }
    @Test
    void createRequest_nonCompliantRequest_throwsAllValidationErrors() {
        ExchangeRequest request = validRequest();
        request.setLessonDate(TUESDAY);
        request.setInterestedSkills(List.of());
        request.setInitialMessage("   ");

        assertRejectedFor(STUDENT_MAIL, request, ExchangeRequestError.INVALID_LESSON_DATE, ExchangeRequestError.INTEREST_SKILLS_MISSING, ExchangeRequestError.MESSAGE_MISSING);
    }
    @Test
    void createRequest_unknownAdvert_throwsAdvertNotAvailable() {
        ExchangeRequest request = validRequest();
        request.setAdvertId("inesistente");
        assertRejected(ExchangeRequestError.ADVERT_NOT_AVAILABLE, request);
    }
    @Test
    void createRequest_removedAdvert_throwsAdvertNotAvailable() {
        adverts.removeAdvert(advert());
        DatabaseCore.commit();

        assertRejected(ExchangeRequestError.ADVERT_NOT_AVAILABLE, validRequest());
    }
    @Test
    void createRequest_slotNotInAdvertAvailability_throwsTimeSlotNotAvailable() {
        ExchangeRequest request = validRequest();
        request.setTimeSlot(new TimeSlot(Weekday.MONDAY, 15 * 60, 17 * 60));

        assertRejected(ExchangeRequestError.TIME_SLOT_NOT_AVAILABLE, request);
    }
    @Test
    void createRequest_interestedSkillNotTaughtInAdvert_throwsInterestSkillNotAvailable() {
        ExchangeRequest request = validRequest();
        request.setInterestedSkills(List.of(new Tag("Matematica"), new Tag("Chimica")));
        assertRejected(ExchangeRequestError.INTEREST_SKILL_NOT_AVAILABLE, request);
    }
    @Test
    void createRequest_requesterWithoutCompatibleSkills_throwsNoCompatibleSkills() {
        registerUser("altro@b.it", OTHER, "Chitarra");
        DatabaseCore.commit();
        assertRejectedFor("altro@b.it", validRequest(), ExchangeRequestError.NO_COMPATIBLE_SKILLS);
    }
    @Test
    void createRequest_lessonStartedToday_throwsLessonAlreadyStarted() {
        manager = managerAt(LocalDateTime.of(2026, 12, 7, 15, 0));
        assertRejected(ExchangeRequestError.LESSON_ALREADY_STARTED, validRequest());
    }
    @Test
    void createRequest_teacherAcceptedExchangeOverlapping_throwsDateOccupied() {
        commit(existing(OTHER, TEACHER, OTHER_ADVERT_ID, ACCEPTED, new TimeSlot(Weekday.MONDAY, 17 * 60, 19 * 60), LESSON_DATE));
        assertRejected(ExchangeRequestError.DATE_OCCUPIED, validRequest());
    }
    @Test
    void createRequest_requesterAcceptedExchangeOverlapping_savesRequest() throws Exception {
        commit(existing(STUDENT, OTHER, OTHER_ADVERT_ID, ACCEPTED, SLOT, LESSON_DATE));
        assertCreated(validRequest());
    }
    @Test
    void findOverlaps_acceptedExchangesAsStudentAndAsTeacher_returnsOnlyOverlappingOnes() throws Exception {
        ExchangeRequest asStudent = existing(STUDENT, OTHER, OTHER_ADVERT_ID, ACCEPTED, new TimeSlot(Weekday.MONDAY, 14 * 60, 16 * 60), LESSON_DATE);
        ExchangeRequest asTeacher = existing(OTHER, STUDENT, OTHER_ADVERT_ID, ACCEPTED, new TimeSlot(Weekday.MONDAY, 17 * 60, 20 * 60), LESSON_DATE);
        commit(asStudent);
        commit(asTeacher);
        commit(existing(STUDENT, OTHER, ADVERT_ID, ACCEPTED, SLOT, LATER_DATE));
        commit(existing(STUDENT, OTHER, ADVERT_ID, WAITING, SLOT, LESSON_DATE));
        commit(existing(OTHER, TEACHER, OTHER_ADVERT_ID, ACCEPTED, SLOT, LESSON_DATE));

        List<ExchangeRequest> overlaps = manager.findOverlaps(STUDENT_MAIL, SLOT, LESSON_DATE);

        assertEquals(Set.of(asStudent.getId(), asTeacher.getId()), overlaps.stream()
                .map(ExchangeRequest::getId)
                .collect(Collectors.toSet()));
    }
    @Test
    void findOverlaps_unknownUser_throwsNotAuthenticated() {
        AuthException thrown = assertThrows(AuthException.class, () -> manager.findOverlaps("sconosciuto@b.it", SLOT, LESSON_DATE));

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
    }
    @Test
    void findOverlaps_malformedDate_throwsInvalidLessonDate() {
        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.findOverlaps(STUDENT_MAIL, SLOT, "7 dicembre"));

        assertEquals(List.of(ExchangeRequestError.INVALID_LESSON_DATE), thrown.getErrors());
    }
    @Test
    void findOccupiedDates_teacherAcceptedExchangesInEitherRole_returnsOnlyOverlappingDatesOfSlotWeekday() throws Exception {
        commit(existing(OTHER, TEACHER, OTHER_ADVERT_ID, ACCEPTED, new TimeSlot(Weekday.MONDAY, 17 * 60, 19 * 60), LESSON_DATE));
        commit(existing(TEACHER, OTHER, OTHER_ADVERT_ID, ACCEPTED, new TimeSlot(Weekday.MONDAY, 14 * 60, 16 * 60), LATER_DATE));
        commit(existing(OTHER, TEACHER, OTHER_ADVERT_ID, ACCEPTED, new TimeSlot(Weekday.TUESDAY, 15 * 60, 18 * 60), TUESDAY));
        List<String> occupied = manager.findOccupiedDates(STUDENT_MAIL, ADVERT_ID, SLOT, "2026-12-01", "2026-12-20");

        assertEquals(List.of(LESSON_DATE, LATER_DATE), occupied);
    }
    @Test
    void findOccupiedDates_teacherExchangesNotAccepted_areIgnored() throws Exception {
        commit(existing(OTHER, TEACHER, OTHER_ADVERT_ID, WAITING, SLOT, LESSON_DATE));
        commit(existing(OTHER, TEACHER, OTHER_ADVERT_ID, REJECTED, SLOT, LATER_DATE));

        assertEquals(List.of(), manager.findOccupiedDates(STUDENT_MAIL, ADVERT_ID, SLOT, "2026-12-01", "2026-12-20"));
    }
    @Test
    void findOccupiedDates_requesterAcceptedExchanges_areNotReported() throws Exception {
        commit(existing(STUDENT, OTHER, OTHER_ADVERT_ID, ACCEPTED, SLOT, LESSON_DATE));

        assertEquals(List.of(), manager.findOccupiedDates(STUDENT_MAIL, ADVERT_ID, SLOT, "2026-12-01", "2026-12-20"));
    }
    @Test
    void findOccupiedDates_rangeBounds_areInclusive() throws Exception {
        commit(existing(OTHER, TEACHER, OTHER_ADVERT_ID, ACCEPTED, SLOT, LESSON_DATE));
        commit(existing(OTHER, TEACHER, OTHER_ADVERT_ID, ACCEPTED, SLOT, LATER_DATE));
        // Verifica che la ricerca includa le date di inizio e fine
        assertEquals(List.of(LESSON_DATE, LATER_DATE), manager.findOccupiedDates(STUDENT_MAIL, ADVERT_ID, SLOT, LESSON_DATE, LATER_DATE));
    }
    @Test
    void findOccupiedDates_unknownUser_throwsNotAuthenticated() {
        AuthException thrown = assertThrows(AuthException.class, () -> manager.findOccupiedDates("sconosciuto@b.it", ADVERT_ID, SLOT, "2026-12-01", "2026-12-20"));
        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
    }
    @Test
    void findOccupiedDates_advertOfTheSameUser_throwsAdvertNotAvailable() {
        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.findOccupiedDates(TEACHER_MAIL, ADVERT_ID, SLOT, "2026-12-01", "2026-12-20"));
        assertEquals(List.of(ExchangeRequestError.ADVERT_NOT_AVAILABLE), thrown.getErrors());
    }
    @Test
    void findOccupiedDates_removedAdvert_throwsAdvertNotAvailable() {
        adverts.removeAdvert(advert());
        DatabaseCore.commit();

        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.findOccupiedDates(STUDENT_MAIL, ADVERT_ID, SLOT, "2026-12-01", "2026-12-20"));

        assertEquals(List.of(ExchangeRequestError.ADVERT_NOT_AVAILABLE), thrown.getErrors());
    }
    @Test
    void findOverlaps_removedAdvert_preservesAcceptedExchange() throws Exception {
        ExchangeRequest accepted = existing(STUDENT, TEACHER, ADVERT_ID, ACCEPTED, SLOT, LESSON_DATE);

        commit(accepted);

        adverts.removeAdvert(advert());
        DatabaseCore.commit();

        List<ExchangeRequest> overlaps = manager.findOverlaps(STUDENT_MAIL, SLOT, LESSON_DATE);

        assertEquals(1, overlaps.size());
        assertEquals(accepted.getId(), overlaps.get(0).getId());
        assertEquals(ACCEPTED, overlaps.get(0).getStatus());
    }
    @Test
    void findOccupiedDates_nullSlot_throwsTimeSlotMissing() {
        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.findOccupiedDates(STUDENT_MAIL, ADVERT_ID, null, "2026-12-01", "2026-12-20"));
        assertEquals(List.of(ExchangeRequestError.TIME_SLOT_MISSING), thrown.getErrors());
    }
    @Test
    void findOccupiedDates_slotWithoutDay_throwsTimeSlotMissing() {
        TimeSlot withoutDay = new TimeSlot(null, 15 * 60, 18 * 60);
        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.findOccupiedDates(STUDENT_MAIL, ADVERT_ID, withoutDay, "2026-12-01", "2026-12-20"));

        assertEquals(List.of(ExchangeRequestError.TIME_SLOT_MISSING), thrown.getErrors());
    }
    @Test
    void findOccupiedDates_slotNotInAdvertAvailability_throwsTimeSlotNotAvailable() {
        TimeSlot other = new TimeSlot(Weekday.MONDAY, 15 * 60, 17 * 60);
        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.findOccupiedDates(STUDENT_MAIL, ADVERT_ID, other, "2026-12-01", "2026-12-20"));

        assertEquals(List.of(ExchangeRequestError.TIME_SLOT_NOT_AVAILABLE), thrown.getErrors());
    }
    @ParameterizedTest
    @CsvSource( {"7 dicembre,2026-12-14", "2026-12-14,2026-12-07", "2026-01-01,2026-12-31", ",2026-12-14", "2026-12-07,"})
    void findOccupiedDates_invalidRange_throwsInvalidRequest(String from, String to) {
        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.findOccupiedDates(STUDENT_MAIL, ADVERT_ID, SLOT, from, to));

        assertEquals(List.of(ExchangeRequestError.INVALID_REQUEST), thrown.getErrors());
    }
    @ParameterizedTest
    @MethodSource("openStatus")
    void createRequest_openRequestOnSameAdvert_throwsOpenRequestExists(ExchangeRequestStatus status) {
        commit(existing(STUDENT, TEACHER, ADVERT_ID, status, SLOT, LATER_DATE));
        assertRejected(ExchangeRequestError.OPEN_REQUEST_EXISTS, validRequest());
    }
    @Test
    void createRequest_rejectedRequestOnSameAdvert_throwsRequestRejected() {
        commit(existing(STUDENT, TEACHER, ADVERT_ID, REJECTED, SLOT, LATER_DATE));
        assertRejected(ExchangeRequestError.REQUEST_REJECTED, validRequest());
    }
    @Test
    void createRequest_acceptedExchangeEndingNow_savesNewRequest() throws Exception {
        commit(existing(STUDENT, TEACHER, ADVERT_ID, ACCEPTED, SLOT, LESSON_DATE));
        manager = managerAt(LocalDateTime.of(2026, 12, 7, 18, 0));
        ExchangeRequest request = validRequest();
        request.setLessonDate(LATER_DATE);
        assertCreated(request);
    }
    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"WAITING", "INVALIDATED"})
    void isOpen_waitingOrInvalidated_returnsTrue(ExchangeRequestStatus status) {
        ExchangeRequest request = existing(STUDENT, TEACHER, ADVERT_ID, status, SLOT, CONCLUDED_DATE);

        assertTrue(ExchangeRequestManager.isOpen(request, NOW));
    }
    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"REJECTED", "RETREATED"})
    void isOpen_rejectedOrRetreated_returnsFalse(ExchangeRequestStatus status) {
        ExchangeRequest request = existing(STUDENT, TEACHER, ADVERT_ID, status, SLOT, LESSON_DATE);

        assertFalse(ExchangeRequestManager.isOpen(request, NOW));
    }
    @Test
    void findBlockingRequest_noRequests_returnsNull() throws Exception {
        assertNull(manager.findBlockingRequest(STUDENT_MAIL, ADVERT_ID));
    }
    @ParameterizedTest
    @MethodSource("openStatus")
    void findBlockingRequest_openRequestOnSameAdvert_returnsIt(ExchangeRequestStatus status) throws Exception {
        ExchangeRequest open = existing(STUDENT, TEACHER, ADVERT_ID, status, SLOT, LATER_DATE);
        commit(open);

        ExchangeRequest blocking = manager.findBlockingRequest(STUDENT_MAIL, ADVERT_ID);

        assertEquals(open.getId(), blocking.getId());
        assertEquals(status, blocking.getStatus());
    }
    @Test
    void findBlockingRequest_rejectedRequestOnSameAdvert_returnsIt() throws Exception {
        ExchangeRequest rejected = existing(STUDENT, TEACHER, ADVERT_ID, REJECTED, SLOT, LATER_DATE);
        commit(rejected);

        ExchangeRequest blocking = manager.findBlockingRequest(STUDENT_MAIL, ADVERT_ID);

        assertEquals(rejected.getId(), blocking.getId());
        assertEquals(REJECTED, blocking.getStatus());
    }
    @Test
    void findBlockingRequest_retreatedRequestOnSameAdvert_returnsNull() throws Exception {
        commit(existing(STUDENT, TEACHER, ADVERT_ID, ExchangeRequestStatus.RETREATED, SLOT, LATER_DATE));

        assertNull(manager.findBlockingRequest(STUDENT_MAIL, ADVERT_ID));
    }
    @Test
    void findBlockingRequest_concludedExchangeOnSameAdvert_returnsNull() throws Exception {
        commit(existing(STUDENT, TEACHER, ADVERT_ID, ACCEPTED, SLOT, CONCLUDED_DATE));

        assertNull(manager.findBlockingRequest(STUDENT_MAIL, ADVERT_ID));
    }
    @Test
    void findBlockingRequest_requestsOfOtherStudentsOnSameAdvert_areIgnored() throws Exception {
        commit(existing(OTHER, TEACHER, ADVERT_ID, WAITING, SLOT, LATER_DATE));
        commit(existing(OTHER, TEACHER, ADVERT_ID, REJECTED, SLOT, LATER_DATE));

        assertNull(manager.findBlockingRequest(STUDENT_MAIL, ADVERT_ID));
    }
    @Test
    void findBlockingRequest_openRequestOnOtherAdvert_returnsNull() throws Exception {
        commit(existing(STUDENT, TEACHER, OTHER_ADVERT_ID, WAITING, SLOT, LATER_DATE));

        assertNull(manager.findBlockingRequest(STUDENT_MAIL, ADVERT_ID));
    }
    @Test
    void findBlockingRequest_unknownAdvert_returnsNull() throws Exception {
        assertNull(manager.findBlockingRequest(STUDENT_MAIL, "inesistente"));
    }
    @Test
    void findBlockingRequest_nullAdvertId_returnsNull() throws Exception {
        assertNull(manager.findBlockingRequest(STUDENT_MAIL, null));
    }
    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"WAITING", "REJECTED"})
    void findBlockingRequest_blockingRequest_givesTheErrorOfCreateRequest(ExchangeRequestStatus status) throws Exception {
        commit(existing(STUDENT, TEACHER, ADVERT_ID, status, SLOT, LATER_DATE));
        ExchangeRequestError error = ExchangeRequestError.blockedBy(manager.findBlockingRequest(STUDENT_MAIL, ADVERT_ID));

        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.createRequest(validRequest(), STUDENT_MAIL));

        assertEquals(List.of(error), thrown.getErrors());
    }
    @Test
    void findBlockingRequest_afterCreatingRequest_returnsWaitingRequest() throws Exception {
        ExchangeRequest created = manager.createRequest(validRequest(), STUDENT_MAIL);

        ExchangeRequest blocking = manager.findBlockingRequest(STUDENT_MAIL, ADVERT_ID);

        assertEquals(created.getId(), blocking.getId());
        assertEquals(WAITING, blocking.getStatus());
    }
    @Test
    void findBlockingRequest_unknownUser_throwsNotAuthenticated() {
        AuthException thrown = assertThrows(AuthException.class, () -> manager.findBlockingRequest("sconosciuto@b.it", ADVERT_ID));

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
    }
    @Test
    void findBlockingRequest_nullEmail_throwsNotAuthenticated() {
        AuthException thrown = assertThrows(AuthException.class, () -> manager.findBlockingRequest(null, ADVERT_ID));

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
    }
    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"WAITING", "INVALIDATED"})
    void getRequestForEdit_editableRequest_returnsRequest(ExchangeRequestStatus status) throws Exception {

        ExchangeRequest original = editableRequest(status);

        ExchangeRequest retrieved = manager.getRequestForEdit(original.getId(), STUDENT_MAIL);

        assertSameRequestData(original, retrieved);
    }
    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"ACCEPTED", "REJECTED", "RETREATED"})
    void getRequestForEdit_nonEditableRequest_throwsRequestNotEditable(ExchangeRequestStatus status) {

        ExchangeRequest original = editableRequest(status);

        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.getRequestForEdit(original.getId(), STUDENT_MAIL));

        assertEquals(List.of(ExchangeRequestError.REQUEST_NOT_EDITABLE), thrown.getErrors());
    }
    @Test
    void getRequestForEdit_requestOfAnotherStudent_throwsRequestNotAvailable() {
        ExchangeRequest original = editableRequest(WAITING);

        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.getRequestForEdit(original.getId(), TEACHER_MAIL));

        assertEquals(List.of(ExchangeRequestError.REQUEST_NOT_AVAILABLE), thrown.getErrors());
    }
    @Test
    void getRequestForEdit_missingOrUnknownId_throwsRequestNotAvailable() {
        for (String id : Arrays.asList(null, "", "   ", "inesistente")) {
            ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.getRequestForEdit(id, STUDENT_MAIL));

            assertEquals(List.of(ExchangeRequestError.REQUEST_NOT_AVAILABLE), thrown.getErrors());
        }
    }
    @Test
    void getRequestForEdit_unauthenticatedUser_throwsNotAuthenticated() {
        ExchangeRequest original = editableRequest(WAITING);

        for (String email : Arrays.asList(null, "sconosciuto@b.it")) {
            AuthException thrown = assertThrows(AuthException.class, () -> manager.getRequestForEdit(original.getId(), email));

            assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
        }
    }
    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"WAITING", "INVALIDATED"})
    void updateRequest_editableRequest_updatesOnlyAllowedFields(ExchangeRequestStatus status) throws Exception {

        ExchangeRequest original = editableRequest(status);
        Set<String> before = storedIds();

        ExchangeRequest updated = manager.updateRequest(original.getId(), form(SLOT, LATER_DATE, List.of(new Tag("Fisica"))), STUDENT_MAIL);

        // Verifica che la modifica sia stata effettivamente confermata
        DatabaseCore.getDB().rollback();

        ExchangeRequest stored = requests.findRequestById(original.getId());

        assertNotNull(stored);
        assertSameRequestData(updated, stored);
        assertEquals(before, storedIds());

        // Campi che devono rimanere invariati
        assertEquals(original.getId(), stored.getId());
        assertEquals(original.getAdvertId(), stored.getAdvertId());
        assertEquals(original.getStudentUsername(), stored.getStudentUsername());
        assertEquals(original.getTeacherUsername(), stored.getTeacherUsername());
        assertEquals(names(original.getOfferedSkills()), names(stored.getOfferedSkills()));
        assertEquals(original.getInitialMessage(), stored.getInitialMessage());

        // Campi modificati
        assertEquals(SLOT, stored.getTimeSlot());
        assertEquals(LATER_DATE, stored.getLessonDate());
        assertEquals(List.of("Fisica"), names(stored.getInterestedSkills()));

        // Stato finale
        assertEquals(WAITING, stored.getStatus());

        // Aggiornamento registrato, in coda a quelli già presenti
        assertEquals(original.getUpdates().size() + 1, stored.getUpdates().size());
        ExchangeRequestUpdate recorded = lastUpdate(stored);
        assertEquals(UpdateReason.MODIFIED, recorded.getReason());
        assertEquals(NOW_DATE, recorded.getAt());
        assertEquals(UpdateAuthor.STUDENT, recorded.getAuthor());
        assertEquals(WAITING, recorded.getStatus());
    }
    @Test
    void updateRequest_editableRequest_keepsSentAtAndUpdatesUpdatedAt() throws Exception {
        ExchangeRequest original = editableRequest(WAITING);
        original.record(new ExchangeRequestUpdate(new Date(2000), UpdateReason.SLOT_REMOVED));
        requests.updateRequest(original);
        DatabaseCore.commit();

        manager.updateRequest(original.getId(), form(SLOT, LATER_DATE, List.of(new Tag("Fisica"))), STUDENT_MAIL);

        ExchangeRequest stored = requests.findRequestById(original.getId());
        assertEquals(EXISTING_AT, stored.getSentAt());
        assertEquals(NOW_DATE, stored.getUpdatedAt());
    }
    @Test
    void updateRequest_editableRequest_keepsEveryFieldOutsideTheUpdatedOnes() throws Exception {
        ExchangeRequest original = editableRequest(INVALIDATED);
        ExchangeRequest before = requests.findRequestById(original.getId());

        manager.updateRequest(original.getId(), form(SLOT, LATER_DATE, List.of(new Tag("Fisica"))), STUDENT_MAIL);

        ExchangeRequest after = requests.findRequestById(original.getId());
        for (Field field : ExchangeRequest.class.getDeclaredFields()) { // Usando la reflection, verifica che tutti i campi non modificati siano rimasti invariati
            if (Modifier.isStatic(field.getModifiers()) || CHANGED_BY_UPDATE.contains(field.getName())) {
                continue;
            }
            field.setAccessible(true);
            assertEquals(comparable(field.get(before)), comparable(field.get(after)), field.getName());
        }
    }
    @Test
    void updateRequest_nullRequest_throwsInvalidRequest() {
        ExchangeRequest original = editableRequest(WAITING);
        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.updateRequest(original.getId(), null, STUDENT_MAIL));

        assertEquals(List.of(ExchangeRequestError.INVALID_REQUEST), thrown.getErrors());
        assertSameRequestData(original, requests.findRequestById(original.getId()));
    }
    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"ACCEPTED", "REJECTED", "RETREATED"})
    void updateRequest_nonEditableRequest_throwsRequestNotEditable(ExchangeRequestStatus status) {

        ExchangeRequest original = editableRequest(status);

        assertUpdateRejected(original, SLOT, LATER_DATE, List.of(new Tag("Fisica")), ExchangeRequestError.REQUEST_NOT_EDITABLE);
    }
    @Test
    void updateRequest_requestOfAnotherStudent_throwsRequestNotAvailable() {
        ExchangeRequest original = editableRequest(WAITING);
        Set<String> before = storedIds();
        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.updateRequest(original.getId(), form(SLOT, LATER_DATE, List.of(new Tag("Fisica"))), TEACHER_MAIL));

        assertEquals(List.of(ExchangeRequestError.REQUEST_NOT_AVAILABLE), thrown.getErrors());
        assertEquals(before, storedIds());
        assertSameRequestData(original, requests.findRequestById(original.getId()));
    }
    @Test
    void updateRequest_missingOrUnknownId_throwsRequestNotAvailable() {
        Set<String> before = storedIds();

        for (String id : Arrays.asList(null, "", "   ", "inesistente")) {
            ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.updateRequest(id, form(SLOT, LATER_DATE, List.of(new Tag("Fisica"))), STUDENT_MAIL));
            assertEquals(List.of(ExchangeRequestError.REQUEST_NOT_AVAILABLE), thrown.getErrors());
        }
        assertEquals(before, storedIds());
    }
    @Test
    void updateRequest_unauthenticatedUser_throwsNotAuthenticated() {
        ExchangeRequest original = editableRequest(WAITING);
        Set<String> before = storedIds();

        for (String email : Arrays.asList(null, "sconosciuto@b.it")) {
            AuthException thrown = assertThrows(AuthException.class, () -> manager.updateRequest(original.getId(), form(SLOT, LATER_DATE, List.of(new Tag("Fisica"))), email));
            assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
        }

        assertEquals(before, storedIds());
        assertSameRequestData(original, requests.findRequestById(original.getId()));
    }
    @Test
    void updateRequest_invalidFields_throwsAllValidationErrors() {
        ExchangeRequest original = editableRequest(WAITING);

        assertUpdateRejected(original, null, null, List.of(), ExchangeRequestError.TIME_SLOT_MISSING, ExchangeRequestError.INVALID_LESSON_DATE, ExchangeRequestError.INTEREST_SKILLS_MISSING);
    }
    @Test
    void updateRequest_skillNotTaught_throwsInterestSkillNotAvailable() {
        ExchangeRequest original = editableRequest(WAITING);

        assertUpdateRejected(original, SLOT, LATER_DATE, List.of(new Tag("Chimica")), ExchangeRequestError.INTEREST_SKILL_NOT_AVAILABLE);
    }
    @Test
    void updateRequest_lessonAlreadyStarted_throwsLessonAlreadyStarted() {
        ExchangeRequest original = editableRequest(WAITING);

        manager = managerAt(LocalDateTime.of(2026, 12, 14, 15, 0));

        assertUpdateRejected(original, SLOT, LATER_DATE, List.of(new Tag("Fisica")), ExchangeRequestError.LESSON_ALREADY_STARTED);
    }
    @Test
    void updateRequest_removedAdvert_throwsAdvertNotAvailable() throws Exception {
        ExchangeRequest original = editableRequest(WAITING);

        adverts.removeAdvert(advert());
        DatabaseCore.commit();

        assertSameRequestData(original, manager.getRequestForEdit(original.getId(), STUDENT_MAIL));

        assertUpdateRejected(original, SLOT, LATER_DATE, List.of(new Tag("Fisica")), ExchangeRequestError.ADVERT_NOT_AVAILABLE);
    }
    @Test
    void updateRequest_teacherAcceptedExchangeOverlapping_throwsDateOccupied() {
        ExchangeRequest original = editableRequest(WAITING);

        commit(existing(OTHER, TEACHER, OTHER_ADVERT_ID, ACCEPTED, SLOT, LATER_DATE));

        assertUpdateRejected(original, SLOT, LATER_DATE, List.of(new Tag("Fisica")), ExchangeRequestError.DATE_OCCUPIED);
    }
    @Test
    void updateRequest_teacherBusyAsStudent_throwsDateOccupied() {
        ExchangeRequest original = editableRequest(WAITING);

        commit(existing(TEACHER, OTHER, OTHER_ADVERT_ID, ACCEPTED, SLOT, LATER_DATE));

        assertUpdateRejected(original, SLOT, LATER_DATE, List.of(new Tag("Fisica")), ExchangeRequestError.DATE_OCCUPIED);
    }
    @Test
    void updateRequest_studentAcceptedExchangeOverlapping_savesRequest() throws Exception {
        ExchangeRequest original = editableRequest(WAITING);

        commit(existing(STUDENT, OTHER, OTHER_ADVERT_ID, ACCEPTED, SLOT, LATER_DATE));

        ExchangeRequest updated = manager.updateRequest(original.getId(), form(SLOT, LATER_DATE, List.of(new Tag("Fisica"))), STUDENT_MAIL);

        assertEquals(WAITING, updated.getStatus());
        assertEquals(LATER_DATE, updated.getLessonDate());

        assertSameRequestData(updated, requests.findRequestById(original.getId()));
    }
    @Test
    void updateRequest_duplicateOrNamelessSkills_storesCanonicalNamesOnce() throws Exception {

        ExchangeRequest original = editableRequest(WAITING);

        ExchangeRequest updated = manager.updateRequest(original.getId(), form(SLOT, LATER_DATE, Arrays.asList(null, new Tag("   "), new Tag(null), new Tag(" fisica "), new Tag("FISICA"))), STUDENT_MAIL);

        assertEquals(List.of("Fisica"), names(updated.getInterestedSkills()));

        assertSameRequestData(updated, requests.findRequestById(original.getId()));
    }
    @Test
    void updateRequest_statusChangedAfterRetrieval_throwsRequestNotEditable() throws Exception {

        ExchangeRequest original = editableRequest(WAITING);

        manager.getRequestForEdit(original.getId(), STUDENT_MAIL);

        ExchangeRequest changed = requests.findRequestById(original.getId());
        changed.record(new ExchangeRequestUpdate(EXISTING_AT, UpdateReason.ACCEPTED));

        requests.updateRequest(changed);
        DatabaseCore.commit();

        assertUpdateRejected(changed, SLOT, LATER_DATE, List.of(new Tag("Fisica")), ExchangeRequestError.REQUEST_NOT_EDITABLE);
    }
    @Test
    void updateRequest_slotRemovedAfterRetrieval_throwsTimeSlotNotAvailable() throws Exception {

        ExchangeRequest original = manager.createRequest(validRequest(), STUDENT_MAIL);

        manager.getRequestForEdit(original.getId(), STUDENT_MAIL);

        Advert modified = adverts.searchAdvertById(ADVERT_ID);

        modified.setAvailability(List.of(new TimeSlot(Weekday.MONDAY, 10 * 60, 12 * 60)));

        adverts.saveAdvert(modified);
        DatabaseCore.commit();

        assertUpdateRejected(original, SLOT, LATER_DATE, List.of(new Tag("Fisica")), ExchangeRequestError.TIME_SLOT_NOT_AVAILABLE);
    }
    @Test
    void updateRequest_skillRemovedAfterRetrieval_throwsInterestSkillNotAvailable() throws Exception {

        ExchangeRequest original = manager.createRequest(validRequest(), STUDENT_MAIL);

        manager.getRequestForEdit(original.getId(), STUDENT_MAIL);

        Advert modified = adverts.searchAdvertById(ADVERT_ID);

        modified.setTaughtSkills(List.of(new Tag("Matematica")));

        adverts.saveAdvert(modified);
        DatabaseCore.commit();

        assertUpdateRejected(original, SLOT, LATER_DATE, List.of(new Tag("Fisica")), ExchangeRequestError.INTEREST_SKILL_NOT_AVAILABLE);
    }
    @Test
    void updateRequest_multipleModifications_recordsEachOneAtItsClockInstant() throws Exception {
        ExchangeRequest original = editableRequest(WAITING);

        manager.updateRequest(original.getId(), form(SLOT, LATER_DATE, List.of(new Tag("Fisica"))), STUDENT_MAIL);

        manager = managerAt(NOW.plusHours(1));

        manager.updateRequest(original.getId(), form(SLOT, LESSON_DATE, List.of(new Tag("Matematica"))), STUDENT_MAIL);

        List<ExchangeRequestUpdate> updates = requests.findRequestById(original.getId()).getUpdates();

        assertEquals(List.of(UpdateReason.SENT, UpdateReason.MODIFIED, UpdateReason.MODIFIED), updates.stream()
                .map(ExchangeRequestUpdate::getReason)
                .toList());
        assertEquals(EXISTING_AT, updates.get(0).getAt());
        assertEquals(NOW_DATE, updates.get(1).getAt());
        assertEquals(Date.from(NOW.plusHours(1).toInstant(ZoneOffset.UTC)), updates.get(2).getAt());
    }
    @Test
    void updateRequest_rejectedModification_recordsNoUpdate() throws Exception {
        ExchangeRequest original = editableRequest(WAITING);

        manager.updateRequest(original.getId(), form(SLOT, LATER_DATE, List.of(new Tag("Fisica"))), STUDENT_MAIL);

        ExchangeRequest stored = requests.findRequestById(original.getId());

        assertUpdateRejected(stored, SLOT, LESSON_DATE, List.of(new Tag("Chimica")), ExchangeRequestError.INTEREST_SKILL_NOT_AVAILABLE);

        assertEquals(List.of(UpdateReason.SENT, UpdateReason.MODIFIED), reasons(requests.findRequestById(original.getId())));
    }
    @Test
    void accept_waitingRequest_recordsAcceptedUpdateAtClockInstant() throws Exception {
        ExchangeRequest original = manager.createRequest(validRequest(), STUDENT_MAIL);
        ExchangeRequest edited = manager.updateRequest(original.getId(), form(SLOT, LATER_DATE, List.of(new Tag("Fisica"))), STUDENT_MAIL);
        LocalDateTime acceptanceTime = NOW.plusHours(1);
        Date acceptanceDate = Date.from(acceptanceTime.toInstant(ZoneOffset.UTC));
        manager = managerAt(acceptanceTime);

        ExchangeRequest accepted = manager.accept(edited.getId(), TEACHER_MAIL);

        assertEquals(ACCEPTED, accepted.getStatus());
        ExchangeRequest stored = requests.findRequestById(edited.getId());
        assertSameRequestData(accepted, stored);
        assertEquals(List.of(UpdateReason.SENT, UpdateReason.MODIFIED, UpdateReason.ACCEPTED), reasons(stored));
        ExchangeRequestUpdate update = lastUpdate(stored);
        assertEquals(acceptanceDate, update.getAt());
        assertEquals(UpdateAuthor.TEACHER, update.getAuthor());
        assertEquals(ACCEPTED, update.getStatus());
        assertEquals(original.getSentAt(), stored.getSentAt());
        assertEquals(acceptanceDate, stored.getUpdatedAt());
    }
    @Test
    void accept_unknownRequest_throwsRequestNotAvailable() {
        assertAcceptError("unknown", TEACHER_MAIL, ExchangeRequestError.REQUEST_NOT_AVAILABLE);
    }
    @Test
    void accept_withoutAuthentication_throwsAuthExceptionBeforeLookingUpRequest() {
        AuthException thrown = assertThrows(AuthException.class, () -> manager.accept("unknown", null));
        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
    }
    @ParameterizedTest
    @CsvSource( {STUDENT_MAIL, "altro@b.it"})
    void accept_asStudentOrOtherUser_hidesRequestStatus(String email) {
        registerUser("altro@b.it", OTHER);
        ExchangeRequest request = editableRequest(INVALIDATED);

        assertAcceptError(request.getId(), email, ExchangeRequestError.REQUEST_NOT_AVAILABLE);
        assertEquals(INVALIDATED, requests.findRequestById(request.getId()).getStatus());
    }
    @Test
    void accept_invalidatedRequest_reportsInvalidationBeforeLessonStart() {
        ExchangeRequest request = existing(STUDENT, TEACHER, ADVERT_ID, INVALIDATED, SLOT, CONCLUDED_DATE);
        commit(request);

        assertAcceptError(request.getId(), TEACHER_MAIL, ExchangeRequestError.REQUEST_INVALIDATED);
    }
    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"ACCEPTED", "REJECTED", "RETREATED"})
    void accept_otherStatuses_reportsUnavailableBeforeLessonStart(ExchangeRequestStatus status) {
        ExchangeRequest request = existing(STUDENT, TEACHER, ADVERT_ID, status, SLOT, CONCLUDED_DATE);
        commit(request);

        assertAcceptError(request.getId(), TEACHER_MAIL, ExchangeRequestError.REQUEST_NOT_AVAILABLE);
        assertEquals(status, requests.findRequestById(request.getId()).getStatus());
    }
    @Test
    void accept_atLessonStart_reportsStartedBeforeOverlap() {
        ExchangeRequest request = existing(STUDENT, TEACHER, ADVERT_ID, WAITING, SLOT, LESSON_DATE);
        commit(request);
        commit(existing(OTHER, TEACHER, OTHER_ADVERT_ID, ACCEPTED, SLOT, LESSON_DATE));
        manager = managerAt(LocalDateTime.of(2026, 12, 7, 15, 0));

        assertAcceptError(request.getId(), TEACHER_MAIL, ExchangeRequestError.LESSON_ALREADY_STARTED);
        ExchangeRequest stored = requests.findRequestById(request.getId());
        assertEquals(INVALIDATED, stored.getStatus());
        assertEquals(UpdateReason.LESSON_STARTED, lastUpdate(stored).getReason());
    }
    @Test
    void accept_afterLessonStart_recordsLessonStartedAtLessonStartAndKeepsItAfterCommit() {
        ExchangeRequest request = existing(STUDENT, TEACHER, ADVERT_ID, WAITING, SLOT, LESSON_DATE);
        commit(request);
        manager = managerAt(LocalDateTime.of(2026, 12, 7, 16, 30));

        assertAcceptError(request.getId(), TEACHER_MAIL, ExchangeRequestError.LESSON_ALREADY_STARTED);

        DatabaseCore.getDB().rollback();
        ExchangeRequest stored = requests.findRequestById(request.getId());
        assertEquals(INVALIDATED, stored.getStatus());
        assertEquals(List.of(UpdateReason.SENT, UpdateReason.LESSON_STARTED), reasons(stored));
        ExchangeRequestUpdate update = lastUpdate(stored);
        assertEquals(LESSON_START, update.getAt());
        assertEquals(UpdateAuthor.SYSTEM, update.getAuthor());
        assertEquals(INVALIDATED, update.getStatus());
    }
    @ParameterizedTest
    @CsvSource( {"altro,docente,TEACHER_BUSY", "docente,altro,STUDENT_BUSY", "studente,altro,STUDENT_BUSY", "altro,studente,TEACHER_BUSY"})
    void accept_overlappingWaitingRequest_invalidatesItByRoleAtAcceptanceInstant(String otherStudent, String otherTeacher, UpdateReason expectedReason) throws Exception {
        ExchangeRequest request = existing(STUDENT, TEACHER, ADVERT_ID, WAITING, SLOT, LESSON_DATE);
        ExchangeRequest overlapping = existing(otherStudent, otherTeacher, OTHER_ADVERT_ID, WAITING, OVERLAPPING_SLOT, LESSON_DATE);
        commit(request);
        commit(overlapping);
        LocalDateTime acceptanceTime = NOW.plusHours(1);
        manager = managerAt(acceptanceTime);

        manager.accept(request.getId(), TEACHER_MAIL);

        DatabaseCore.getDB().rollback();
        ExchangeRequest stored = requests.findRequestById(overlapping.getId());
        assertEquals(INVALIDATED, stored.getStatus());
        assertEquals(List.of(UpdateReason.SENT, expectedReason), reasons(stored));
        ExchangeRequestUpdate update = lastUpdate(stored);
        assertEquals(Date.from(acceptanceTime.toInstant(ZoneOffset.UTC)), update.getAt());
        assertEquals(UpdateAuthor.SYSTEM, update.getAuthor());
        assertEquals(INVALIDATED, update.getStatus());
    }
    @Test
    void accept_overlappingWaitingRequestBetweenSameUsers_invalidatesItOnce() throws Exception {
        ExchangeRequest request = existing(STUDENT, TEACHER, ADVERT_ID, WAITING, SLOT, LESSON_DATE);
        ExchangeRequest overlapping = existing(STUDENT, TEACHER, OTHER_ADVERT_ID, WAITING, OVERLAPPING_SLOT, LESSON_DATE);
        commit(request);
        commit(overlapping);

        manager.accept(request.getId(), TEACHER_MAIL);

        assertEquals(List.of(UpdateReason.SENT, UpdateReason.TEACHER_BUSY), reasons(requests.findRequestById(overlapping.getId())));
    }
    @Test
    void accept_requestInvalidatedByConflict_doesNotInvalidateOtherRequests() {
        ExchangeRequest request = existing(STUDENT, TEACHER, ADVERT_ID, WAITING, SLOT, LESSON_DATE);
        ExchangeRequest overlapping = existing(OTHER, TEACHER, OTHER_ADVERT_ID, WAITING, OVERLAPPING_SLOT, LESSON_DATE);
        commit(request);
        commit(overlapping);
        commit(existing("terzo", TEACHER, "advert-3", ACCEPTED, SLOT, LESSON_DATE));

        assertAcceptError(request.getId(), TEACHER_MAIL, ExchangeRequestError.TEACHER_BUSY);

        assertEquals(WAITING, requests.findRequestById(overlapping.getId()).getStatus());
    }
    @Test
    void invalidateStartedLessons_severalRequests_invalidatesOnlyThoseWithStartedLesson() {
        ExchangeRequest started = existing(STUDENT, TEACHER, ADVERT_ID, WAITING, SLOT, LESSON_DATE);
        ExchangeRequest otherStarted = existing(OTHER, TEACHER, OTHER_ADVERT_ID, WAITING, SLOT, CONCLUDED_DATE);
        ExchangeRequest notStarted = existing(STUDENT, TEACHER, OTHER_ADVERT_ID, WAITING, SLOT, LATER_DATE);
        commit(started);
        commit(otherStarted);
        commit(notStarted);
        manager = managerAt(LocalDateTime.of(2026, 12, 7, 16, 0));

        manager.invalidateStartedLessons();

        assertEquals(INVALIDATED, requests.findRequestById(started.getId()).getStatus());
        assertEquals(INVALIDATED, requests.findRequestById(otherStarted.getId()).getStatus());
        assertEquals(WAITING, requests.findRequestById(notStarted.getId()).getStatus());
        assertEquals(1, requests.findRequestById(notStarted.getId()).getUpdates().size());
    }
    @Test
    void invalidateStartedLessons_startedLessonOfNotWaitingRequest_leavesRequestUnchanged() {
        ExchangeRequest request = existing(STUDENT, TEACHER, ADVERT_ID, ACCEPTED, SLOT, LESSON_DATE);
        commit(request);
        manager = managerAt(LocalDateTime.of(2026, 12, 7, 16, 0));

        manager.invalidateStartedLessons();
        ExchangeRequest stored = requests.findRequestById(request.getId());

        assertEquals(ACCEPTED, stored.getStatus());
        assertEquals(1, stored.getUpdates().size());
    }
    @Test
    void invalidateStartedLessons_requestWithoutValidLesson_skipsIt() {
        ExchangeRequest request = existing(STUDENT, TEACHER, ADVERT_ID, WAITING, SLOT, null);
        commit(request);
        manager = managerAt(LocalDateTime.of(2026, 12, 7, 16, 0));

        assertDoesNotThrow(manager::invalidateStartedLessons);

        assertEquals(WAITING, requests.findRequestById(request.getId()).getStatus());
    }
    @Test
    void invalidateStartedLessons_calledTwice_recordsLessonStartedOnce() {
        ExchangeRequest request = existing(STUDENT, TEACHER, ADVERT_ID, WAITING, SLOT, LESSON_DATE);
        commit(request);
        manager = managerAt(LocalDateTime.of(2026, 12, 7, 16, 0));

        manager.invalidateStartedLessons();
        manager.invalidateStartedLessons();

        assertEquals(List.of(UpdateReason.SENT, UpdateReason.LESSON_STARTED), reasons(requests.findRequestById(request.getId())));
    }
    @Test
    void invalidateStartedLessons_clockInAnotherZone_recordsLessonStartInThatZone() {
        ExchangeRequest request = existing(STUDENT, TEACHER, ADVERT_ID, WAITING, SLOT, LESSON_DATE);
        commit(request);
        // 16:30 a Roma: la lezione delle 15:00 è iniziata alle 14:00 UTC
        manager = managerWith(Clock.fixed(Instant.parse("2026-12-07T15:30:00Z"), ZoneId.of("Europe/Rome")));

        manager.invalidateStartedLessons();

        ExchangeRequest stored = requests.findRequestById(request.getId());
        assertEquals(INVALIDATED, stored.getStatus());
        assertEquals(Date.from(Instant.parse("2026-12-07T14:00:00Z")), lastUpdate(stored).getAt());
    }
    @ParameterizedTest
    @CsvSource( {"altro,docente,TEACHER_BUSY,TEACHER_BUSY", "docente,altro,TEACHER_BUSY,TEACHER_BUSY", "altro,studente,STUDENT_BUSY,STUDENT_BUSY", "studente,altro,STUDENT_BUSY,STUDENT_BUSY"})
    void accept_overlappingAcceptedExchange_invalidatesRegardlessOfPreviousRole(String busyStudent, String busyTeacher, ExchangeRequestError expected, UpdateReason expectedReason) throws Exception {
        ExchangeRequest request = manager.createRequest(validRequest(), STUDENT_MAIL);
        manager.updateRequest(request.getId(), form(SLOT, LATER_DATE, List.of(new Tag("Fisica"))), STUDENT_MAIL);
        TimeSlot overlappingSlot = new TimeSlot(Weekday.MONDAY, 17 * 60, 19 * 60);
        commit(existing(busyStudent, busyTeacher, OTHER_ADVERT_ID, ACCEPTED, overlappingSlot, LATER_DATE));
        LocalDateTime acceptanceTime = NOW.plusHours(1);
        manager = managerAt(acceptanceTime);

        assertAcceptError(request.getId(), TEACHER_MAIL, expected);
        // Il secondo tentativo annulla la propria transazione. L'invalidazione deve restare confermata.
        assertAcceptError(request.getId(), TEACHER_MAIL, ExchangeRequestError.REQUEST_INVALIDATED);

        ExchangeRequest stored = requests.findRequestById(request.getId());
        assertEquals(INVALIDATED, stored.getStatus());
        assertEquals(List.of(UpdateReason.SENT, UpdateReason.MODIFIED, expectedReason), reasons(stored));
        ExchangeRequestUpdate update = lastUpdate(stored);
        assertEquals(Date.from(acceptanceTime.toInstant(ZoneOffset.UTC)), update.getAt());
        assertEquals(UpdateAuthor.SYSTEM, update.getAuthor());
        assertEquals(INVALIDATED, update.getStatus());
    }
    @Test
    void accept_bothParticipantsBusy_prioritizesTeacher() {
        ExchangeRequest request = existing(STUDENT, TEACHER, ADVERT_ID, WAITING, SLOT, LESSON_DATE);
        commit(request);
        commit(existing(OTHER, TEACHER, OTHER_ADVERT_ID, ACCEPTED, SLOT, LESSON_DATE));
        commit(existing(STUDENT, OTHER, OTHER_ADVERT_ID, ACCEPTED, SLOT, LESSON_DATE));

        assertAcceptError(request.getId(), TEACHER_MAIL, ExchangeRequestError.TEACHER_BUSY);
        ExchangeRequest stored = requests.findRequestById(request.getId());
        assertEquals(INVALIDATED, stored.getStatus());
        assertEquals(UpdateReason.TEACHER_BUSY, lastUpdate(stored).getReason());
    }
    @Test
    void accept_missingLessonDate_returnsDomainError() {
        ExchangeRequest request = existing(STUDENT, TEACHER, ADVERT_ID, WAITING, SLOT, null);
        commit(request);

        assertAcceptError(request.getId(), TEACHER_MAIL, ExchangeRequestError.INVALID_LESSON_DATE);
        assertEquals(WAITING, requests.findRequestById(request.getId()).getStatus());
    }
    @Test
    void accept_concurrentOverlappingRequests_acceptsOnlyOne() throws Exception {
        ExchangeRequest first = existing(STUDENT, TEACHER, ADVERT_ID, WAITING, SLOT, LESSON_DATE);
        ExchangeRequest second = existing(OTHER, TEACHER, OTHER_ADVERT_ID, WAITING, SLOT, LESSON_DATE);
        commit(first);
        commit(second);
        ExchangeRequestManager otherManager = managerAt(NOW);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<List<ExchangeRequestError>> firstResult = executor.submit(() -> acceptAfter(start, manager, first));
            Future<List<ExchangeRequestError>> secondResult = executor.submit(() -> acceptAfter(start, otherManager, second));
            start.countDown();

            assertEquals(
                    Set.of(List.of(), List.of(ExchangeRequestError.REQUEST_INVALIDATED)),
                    Set.of(firstResult.get(5, TimeUnit.SECONDS), secondResult.get(5, TimeUnit.SECONDS))
            );
            assertEquals(Set.of(ACCEPTED, INVALIDATED), Set.of(requests.findRequestById(first.getId())
                    .getStatus(), requests.findRequestById(second.getId()).getStatus()));
        } finally {
            executor.shutdownNow();
        }
    }

    private static List<ExchangeRequestError> acceptAfter(CountDownLatch start, ExchangeRequestManager manager, ExchangeRequest request) throws Exception {
        start.await();
        try {
            manager.accept(request.getId(), TEACHER_MAIL);
            return List.of();
        } catch (ExchangeRequestException error) {
            return error.getErrors();
        }
    }

    private void assertAcceptError(String requestId, String email, ExchangeRequestError expected) {
        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.accept(requestId, email));
        assertEquals(List.of(expected), thrown.getErrors());
    }
    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"WAITING", "INVALIDATED"})
    void reject_editableRequest_recordsRejectedUpdateAtClockInstant(ExchangeRequestStatus status) throws Exception {
        ExchangeRequest original = editableRequest(status);

        ExchangeRequest rejected = manager.reject(original.getId(), TEACHER_MAIL);

        DatabaseCore.getDB().rollback();

        ExchangeRequest stored = requests.findRequestById(original.getId());

        assertEquals(REJECTED, rejected.getStatus());
        assertEquals(REJECTED, stored.getStatus());
        assertEquals(original.getId(), stored.getId());
        assertEquals(original.getUpdates().size() + 1, stored.getUpdates().size());
        ExchangeRequestUpdate update = lastUpdate(stored);
        assertEquals(UpdateReason.REJECTED, update.getReason());
        assertEquals(NOW_DATE, update.getAt());
        assertEquals(UpdateAuthor.TEACHER, update.getAuthor());
        assertEquals(REJECTED, update.getStatus());
        assertSameRequestData(rejected, stored);
    }
    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"WAITING", "INVALIDATED"})
    void retreat_editableRequest_recordsRetreatedUpdateAtClockInstant(ExchangeRequestStatus status) throws Exception {
        ExchangeRequest original = editableRequest(status);

        ExchangeRequest retreated = manager.retreat(original.getId(), STUDENT_MAIL);

        DatabaseCore.getDB().rollback();

        ExchangeRequest stored = requests.findRequestById(original.getId());

        assertEquals(ExchangeRequestStatus.RETREATED, retreated.getStatus());
        assertEquals(ExchangeRequestStatus.RETREATED, stored.getStatus());
        assertEquals(original.getId(), stored.getId());
        assertEquals(original.getUpdates().size() + 1, stored.getUpdates().size());
        ExchangeRequestUpdate update = lastUpdate(stored);
        assertEquals(UpdateReason.RETREATED, update.getReason());
        assertEquals(NOW_DATE, update.getAt());
        assertEquals(UpdateAuthor.STUDENT, update.getAuthor());
        assertEquals(ExchangeRequestStatus.RETREATED, update.getStatus());
        assertSameRequestData(retreated, stored);
    }
    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"ACCEPTED", "REJECTED", "RETREATED"})
    void rejectAndRetreat_nonEditableRequest_throwsRequestNotAvailable(ExchangeRequestStatus status) {
        ExchangeRequest original = editableRequest(status);

        ExchangeRequestException rejection = assertThrows(ExchangeRequestException.class, () -> manager.reject(original.getId(), TEACHER_MAIL));

        ExchangeRequestException retreat = assertThrows(ExchangeRequestException.class, () -> manager.retreat(original.getId(), STUDENT_MAIL));

        assertEquals(List.of(ExchangeRequestError.REQUEST_NOT_AVAILABLE), rejection.getErrors());
        assertEquals(List.of(ExchangeRequestError.REQUEST_NOT_AVAILABLE), retreat.getErrors());

        ExchangeRequest stored = requests.findRequestById(original.getId());

        assertSameRequestData(original, stored);
        assertEquals(original.getUpdatedAt(), stored.getUpdatedAt());
    }
    @Test
    void rejectAndRetreat_unauthorizedUser_throwsRequestNotAvailable() {
        registerUser("altro@b.it", OTHER);
        DatabaseCore.commit();

        ExchangeRequest original = editableRequest(WAITING);

        for (String email : List.of(STUDENT_MAIL, "altro@b.it")) {
            ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.reject(original.getId(), email));

            assertEquals(List.of(ExchangeRequestError.REQUEST_NOT_AVAILABLE), thrown.getErrors());
        }

        for (String email : List.of(TEACHER_MAIL, "altro@b.it")) {
            ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.retreat(original.getId(), email));

            assertEquals(List.of(ExchangeRequestError.REQUEST_NOT_AVAILABLE), thrown.getErrors());
        }

        ExchangeRequest stored = requests.findRequestById(original.getId());

        assertSameRequestData(original, stored);
        assertEquals(original.getUpdatedAt(), stored.getUpdatedAt());
    }
    @Test
    void rejectAndRetreat_unauthenticatedUser_throwsNotAuthenticated() {
        ExchangeRequest original = editableRequest(WAITING);

        for (String email : Arrays.asList(null, "sconosciuto@b.it")) {
            AuthException rejection = assertThrows(AuthException.class, () -> manager.reject(original.getId(), email));

            AuthException retreat = assertThrows(AuthException.class, () -> manager.retreat(original.getId(), email));

            assertEquals(AuthError.NOT_AUTHENTICATED, rejection.getError());
            assertEquals(AuthError.NOT_AUTHENTICATED, retreat.getError());
        }

        assertSameRequestData(original, requests.findRequestById(original.getId()));
    }
    @Test
    void rejectAndRetreat_missingOrUnknownId_throwsRequestNotAvailable() {
        for (String id : Arrays.asList(null, "", "   ", "inesistente")) {
            ExchangeRequestException rejection = assertThrows(ExchangeRequestException.class, () -> manager.reject(id, TEACHER_MAIL));

            ExchangeRequestException retreat = assertThrows(ExchangeRequestException.class, () -> manager.retreat(id, STUDENT_MAIL));

            assertEquals(List.of(ExchangeRequestError.REQUEST_NOT_AVAILABLE), rejection.getErrors());
            assertEquals(List.of(ExchangeRequestError.REQUEST_NOT_AVAILABLE), retreat.getErrors());
        }
    }
    @ParameterizedTest
    @EnumSource(value = UpdateReason.class, names = {"REJECTED", "RETREATED"})
    void rejectAndRetreat_afterModification_keepEarlierUpdates(UpdateReason reason) throws Exception {
        ExchangeRequest original = manager.createRequest(validRequest(), STUDENT_MAIL);

        ExchangeRequest edited = manager.updateRequest(original.getId(), form(SLOT, LATER_DATE, List.of(new Tag("Fisica"))), STUDENT_MAIL);

        LocalDateTime transitionTime = NOW.plusHours(1);
        manager = managerAt(transitionTime);

        ExchangeRequest updated = reason == UpdateReason.REJECTED ? manager.reject(edited.getId(), TEACHER_MAIL) : manager.retreat(edited.getId(), STUDENT_MAIL);

        DatabaseCore.getDB().rollback();

        ExchangeRequest stored = requests.findRequestById(original.getId());

        assertEquals(reason.getStatus(), stored.getStatus());
        assertEquals(original.getSentAt(), stored.getSentAt());
        assertEquals(Date.from(transitionTime.toInstant(ZoneOffset.UTC)), stored.getUpdatedAt());
        assertSameRequestData(updated, stored);
        assertEquals(List.of(UpdateReason.SENT, UpdateReason.MODIFIED, reason), reasons(stored));

        assertFalse(ExchangeRequestManager.isOpen(stored, transitionTime));
    }
    @Test
    void reject_preventsNewRequestOnSameAdvert() throws Exception {
        ExchangeRequest original = manager.createRequest(validRequest(), STUDENT_MAIL);

        manager.reject(original.getId(), TEACHER_MAIL);

        assertRejected(ExchangeRequestError.REQUEST_REJECTED, validRequest());
    }
    @Test
    void retreat_allowsNewRequestOnSameAdvert() throws Exception {
        ExchangeRequest original = manager.createRequest(validRequest(), STUDENT_MAIL);

        manager.retreat(original.getId(), STUDENT_MAIL);

        ExchangeRequest created = manager.createRequest(validRequest(), STUDENT_MAIL);

        assertNotEquals(original.getId(), created.getId());
        assertEquals(WAITING, created.getStatus());
        assertEquals(ExchangeRequestStatus.RETREATED, requests.findRequestById(original.getId()).getStatus());
    }
    @Test
    void getReceivedRequests_returnsOnlyReceivedRequestsInAllStatusesWithAdvertTitles() throws Exception {

        Advert removed = advert();
        removed.setId(OTHER_ADVERT_ID);
        removed.setTitle("Annuncio rimosso");

        adverts.saveAdvert(removed);
        adverts.removeAdvert(removed);
        DatabaseCore.commit();

        List<ExchangeRequest> expected = new ArrayList<>();

        for (ExchangeRequestStatus status : statusesWithReason()) {

            ExchangeRequest request = existing(STUDENT, TEACHER, ADVERT_ID, status, SLOT, LESSON_DATE);

            commit(request);
            expected.add(request);
        }

        ExchangeRequest removedRequest = existing(STUDENT, TEACHER, OTHER_ADVERT_ID, REJECTED, SLOT, LESSON_DATE);

        ExchangeRequest missingRequest = existing(STUDENT, TEACHER, "missing-advert", ExchangeRequestStatus.RETREATED, SLOT, LESSON_DATE);

        commit(removedRequest);
        commit(missingRequest);

        expected.add(removedRequest);
        expected.add(missingRequest);

        // Richiesta inviata dall'insegnante nel ruolo di studente
        commit(existing(TEACHER, OTHER, OTHER_ADVERT_ID, WAITING, SLOT, LESSON_DATE));

        // Richiesta appartenente ad altri utenti
        commit(existing(STUDENT, OTHER, OTHER_ADVERT_ID, WAITING, SLOT, LESSON_DATE));

        List<ReceivedExchangeRequest> received = manager.getReceivedRequests(TEACHER_MAIL);

        assertEquals(expected.size(), received.size());

        assertEquals(expected.stream().map(ExchangeRequest::getId).collect(Collectors.toSet()), received.stream()
                .map(item -> item.getRequest().getId())
                .collect(Collectors.toSet()));

        for (ReceivedExchangeRequest item : received) {

            ExchangeRequest actual = item.getRequest();

            ExchangeRequest original = expected.stream()
                    .filter(r -> r.getId().equals(actual.getId()))
                    .findFirst()
                    .orElseThrow();

            assertSameRequestData(original, actual);

            if (ADVERT_ID.equals(actual.getAdvertId())) {
                assertEquals("Ripetizioni", item.getAdvertTitle());
            } else if (OTHER_ADVERT_ID.equals(actual.getAdvertId())) {
                assertEquals("Annuncio rimosso", item.getAdvertTitle());
            } else {
                assertNull(item.getAdvertTitle());
            }
        }
    }
    @Test
    void getReceivedRequests_withoutReceivedRequests_returnsEmptyList() throws Exception {

        assertTrue(manager.getReceivedRequests(TEACHER_MAIL).isEmpty());

        commit(existing(TEACHER, OTHER, OTHER_ADVERT_ID, WAITING, SLOT, LESSON_DATE));

        assertTrue(manager.getReceivedRequests(TEACHER_MAIL).isEmpty());
    }
    @Test
    void getReceivedRequests_unauthenticatedUser_throwsNotAuthenticated() {

        for (String email : Arrays.asList(null, "sconosciuto@b.it")) {

            AuthException thrown = assertThrows(AuthException.class, () -> manager.getReceivedRequests(email));

            assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
        }
    }
}
