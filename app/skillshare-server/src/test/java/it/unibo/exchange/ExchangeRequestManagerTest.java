package it.unibo.exchange;

import it.unibo.adv.AdvRepository;
import it.unibo.adv.Advert;
import it.unibo.adv.TimeSlot;
import it.unibo.adv.Weekday;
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
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class ExchangeRequestManagerTest {
    private static final String STUDENT_MAIL = "studente@b.it";
    private static final String STUDENT = "studente";
    private static final String TEACHER_MAIL = "docente@b.it";
    private static final String TEACHER = "docente";
    private static final String OTHER = "altro";
    private static final String ADVERT_ID = "advert-1";
    private static final String OTHER_ADVERT_ID = "advert-2";

    // Il 7 e il 14 dicembre 2026 sono lunedì; il 30 novembre e il 23 novembre sono lunedì passati; l'8 dicembre è martedì
    private static final String LESSON_DATE = "2026-12-07";
    private static final String LATER_DATE = "2026-12-14";
    private static final String PAST_DATE = "2026-11-30";
    private static final String CONCLUDED_DATE = "2026-11-23";
    private static final String TUESDAY = "2026-12-08";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 10, 0);   // martedì
    private static final TimeSlot SLOT = new TimeSlot(Weekday.MONDAY, 15 * 60, 18 * 60);

    private ExchangeRequestRepository requests;
    private AdvRepository adverts;
    private UserRepository users;
    private ExchangeRequestManager manager;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        requests = new ExchangeRequestRepository();
        adverts = new AdvRepository();
        users = new UserRepository();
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

    private ExchangeRequestManager managerAt(LocalDateTime now) {
        Clock clock = Clock.fixed(now.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        return new ExchangeRequestManager(requests, adverts, users, new DatabaseTransactionRunner(), clock);
    }

    private void registerUser(String mail, String username, String... tagNames) {
        User profile = new User(mail);
        profile.setUsername(username);
        users.save(new StoredUser(profile, "pwdHash"));

        List<Tag> tags = new ArrayList<>();
        for (String tagName : tagNames)
            tags.add(new Tag(tagName));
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

    private static ExchangeRequest existing(String requester, String recipient, String advertId, ExchangeRequestStatus status, TimeSlot slot, String date) {
        ExchangeRequest request = new ExchangeRequest();
        request.setId(requester + "-" + recipient + "-" + advertId + "-" + status + "-" + date);
        request.setAdvertId(advertId);
        request.setRequesterUsername(requester);
        request.setRecipientUsername(recipient);
        request.setTimeSlot(slot);
        request.setLessonDate(date);
        request.setStatus(status);
        return request;
    }

    // Il manager può annullare la transazione: le richieste di partenza vanno confermate prima
    private void commit(ExchangeRequest request) {
        requests.saveRequest(request);
        DatabaseCore.commit();
    }

    private static Set<String> storedIds() {
        ConcurrentMap<String, ExchangeRequest> all = DatabaseCore.collection(CollectionName.EXCHANGE_REQUESTS);
        return new HashSet<>(all.keySet());
    }

    private void assertRejected(ExchangeRequestError expected, ExchangeRequest request) {
        Set<String> before = storedIds();

        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.createRequest(request, STUDENT_MAIL));

        assertEquals(expected, thrown.getError());
        assertEquals(before, storedIds());
    }

    private static List<String> names(List<Tag> tags) {
        return tags.stream().map(Tag::getName).toList();
    }

    @Test
    void createRequest_validRequest_savesPendingRequestWithServerAssignedData() throws Exception {
        ExchangeRequest created = manager.createRequest(validRequest(), STUDENT_MAIL);

        ExchangeRequest stored = requests.findRequestById(created.getId());
        assertNotNull(stored);
        assertEquals(ExchangeRequestStatus.WAITING, stored.getStatus());
        assertEquals(ADVERT_ID, stored.getAdvertId());
        assertEquals(STUDENT, stored.getRequesterUsername());
        assertEquals(TEACHER, stored.getRecipientUsername());
        assertEquals(SLOT, stored.getTimeSlot());
        assertEquals(LESSON_DATE, stored.getLessonDate());
        assertEquals(List.of("Matematica", "Fisica"), names(stored.getInterestedSkills()));
        assertEquals("Ciao, vorrei imparare", stored.getInitialMessage());
    }

    @Test
    void createRequest_validRequest_offersOnlyRequesterSkillsInTheCounterpart() throws Exception {
        ExchangeRequest created = manager.createRequest(validRequest(), STUDENT_MAIL);

        assertEquals(List.of("Cucina"), names(requests.findRequestById(created.getId()).getOfferedSkills()));
    }

    @Test
    void createRequest_validRequest_isCommitted() throws Exception {
        ExchangeRequest created = manager.createRequest(validRequest(), STUDENT_MAIL);

        DatabaseCore.getDB().rollback();

        assertNotNull(requests.findRequestById(created.getId()));
    }

    @Test
    void createRequest_fieldsAssignedByClient_areIgnored() throws Exception {
        ExchangeRequest request = validRequest();
        request.setId("client-id");
        request.setRequesterUsername(OTHER);
        request.setRecipientUsername(OTHER);
        request.setOfferedSkills(List.of(new Tag("Chitarra")));
        request.setStatus(ExchangeRequestStatus.ACCEPTED);

        ExchangeRequest created = manager.createRequest(request, STUDENT_MAIL);

        assertNotEquals("client-id", created.getId());
        assertNull(requests.findRequestById("client-id"));
        ExchangeRequest stored = requests.findRequestById(created.getId());
        assertEquals(STUDENT, stored.getRequesterUsername());
        assertEquals(TEACHER, stored.getRecipientUsername());
        assertEquals(List.of("Cucina"), names(stored.getOfferedSkills()));
        assertEquals(ExchangeRequestStatus.WAITING, stored.getStatus());
    }

    @Test
    void createRequest_interestedSkillsWithDifferentCaseAndDuplicates_storesAdvertNamesOnce() throws Exception {
        ExchangeRequest request = validRequest();
        request.setInterestedSkills(List.of(new Tag(" matematica "), new Tag("MATEMATICA")));

        ExchangeRequest created = manager.createRequest(request, STUDENT_MAIL);

        assertEquals(List.of("Matematica"), names(created.getInterestedSkills()));
    }

    @Test
    void createRequest_messageWithSurroundingSpaces_storesTrimmedMessage() throws Exception {
        ExchangeRequest request = validRequest();
        request.setInitialMessage("  Ciao  ");

        ExchangeRequest created = manager.createRequest(request, STUDENT_MAIL);

        assertEquals("Ciao", created.getInitialMessage());
    }

    @Test
    void createRequest_lessonLaterToday_savesRequest() throws Exception {
        manager = managerAt(LocalDateTime.of(2026, 12, 7, 14, 59));

        ExchangeRequest created = manager.createRequest(validRequest(), STUDENT_MAIL);

        assertNotNull(requests.findRequestById(created.getId()));
    }

    @Test
    void createRequest_unknownUser_throwsNotAuthenticatedAndSavesNothing() {
        Set<String> before = storedIds();

        AuthException thrown = assertThrows(AuthException.class, () -> manager.createRequest(validRequest(), "sconosciuto@b.it"));

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
        assertEquals(before, storedIds());
    }

    @Test
    void createRequest_nullEmail_throwsNotAuthenticated() {
        AuthException thrown = assertThrows(AuthException.class, () -> manager.createRequest(validRequest(), null));

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
    }

    @Test
    void createRequest_nullRequest_throwsInvalidRequest() {
        assertRejected(ExchangeRequestError.INVALID_REQUEST, null);
    }

    @Test
    void createRequest_missingAdvertId_throwsInvalidRequest() {
        ExchangeRequest request = validRequest();
        request.setAdvertId(" ");

        assertRejected(ExchangeRequestError.INVALID_REQUEST, request);
    }

    @Test
    void createRequest_missingTimeSlot_throwsInvalidRequest() {
        ExchangeRequest request = validRequest();
        request.setTimeSlot(null);

        assertRejected(ExchangeRequestError.INVALID_REQUEST, request);
    }

    @Test
    void createRequest_missingDate_throwsInvalidRequest() {
        ExchangeRequest request = validRequest();
        request.setLessonDate(null);

        assertRejected(ExchangeRequestError.INVALID_REQUEST, request);
    }

    @Test
    void createRequest_malformedDate_throwsInvalidRequest() {
        ExchangeRequest request = validRequest();
        request.setLessonDate("07/12/2026");

        assertRejected(ExchangeRequestError.INVALID_REQUEST, request);
    }

    @Test
    void createRequest_dateOnDifferentWeekdayThanSlot_throwsInvalidRequest() {
        ExchangeRequest request = validRequest();
        request.setLessonDate(TUESDAY);

        assertRejected(ExchangeRequestError.INVALID_REQUEST, request);
    }

    @Test
    void createRequest_blankMessage_throwsInvalidRequest() {
        ExchangeRequest request = validRequest();
        request.setInitialMessage("   ");

        assertRejected(ExchangeRequestError.INVALID_REQUEST, request);
    }

    @Test
    void createRequest_noInterestedSkills_throwsInvalidRequest() {
        ExchangeRequest request = validRequest();
        request.setInterestedSkills(List.of());

        assertRejected(ExchangeRequestError.INVALID_REQUEST, request);
    }

    @Test
    void createRequest_unknownAdvert_throwsAdvertNotAvailable() {
        ExchangeRequest request = validRequest();
        request.setAdvertId("inesistente");

        assertRejected(ExchangeRequestError.ADVERT_NOT_AVAILABLE, request);
    }

    @Test
    void createRequest_advertOfTheRequester_throwsAdvertNotAvailableAndSavesNothing() {
        Set<String> before = storedIds();

        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.createRequest(validRequest(), TEACHER_MAIL));

        assertEquals(ExchangeRequestError.ADVERT_NOT_AVAILABLE, thrown.getError());
        assertEquals(before, storedIds());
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
        Set<String> before = storedIds();

        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.createRequest(validRequest(), "altro@b.it"));

        assertEquals(ExchangeRequestError.NO_COMPATIBLE_SKILLS, thrown.getError());
        assertEquals(before, storedIds());
    }

    @Test
    void createRequest_dateInThePast_throwsLessonAlreadyStarted() {
        ExchangeRequest request = validRequest();
        request.setLessonDate(PAST_DATE);

        assertRejected(ExchangeRequestError.LESSON_ALREADY_STARTED, request);
    }

    @Test
    void createRequest_lessonStartedToday_throwsLessonAlreadyStarted() {
        manager = managerAt(LocalDateTime.of(2026, 12, 7, 15, 0));

        assertRejected(ExchangeRequestError.LESSON_ALREADY_STARTED, validRequest());
    }

    @Test
    void createRequest_teacherAcceptedExchangeOverlapping_throwsDateOccupied() {
        commit(existing(OTHER, TEACHER, OTHER_ADVERT_ID, ExchangeRequestStatus.ACCEPTED, new TimeSlot(Weekday.MONDAY, 17 * 60, 19 * 60), LESSON_DATE));

        assertRejected(ExchangeRequestError.DATE_OCCUPIED, validRequest());
    }

    @Test
    void createRequest_teacherAcceptedExchangeAsStudentOverlapping_throwsDateOccupied() {
        commit(existing(TEACHER, OTHER, OTHER_ADVERT_ID, ExchangeRequestStatus.ACCEPTED, new TimeSlot(Weekday.MONDAY, 14 * 60, 16 * 60), LESSON_DATE));

        assertRejected(ExchangeRequestError.DATE_OCCUPIED, validRequest());
    }

    @Test
    void createRequest_teacherAcceptedExchangeEndingWhenLessonStarts_savesRequest() throws Exception {
        commit(existing(OTHER, TEACHER, OTHER_ADVERT_ID, ExchangeRequestStatus.ACCEPTED, new TimeSlot(Weekday.MONDAY, 13 * 60, 15 * 60), LESSON_DATE));

        ExchangeRequest created = manager.createRequest(validRequest(), STUDENT_MAIL);

        assertNotNull(requests.findRequestById(created.getId()));
    }

    @Test
    void createRequest_teacherAcceptedExchangeOnAnotherDate_savesRequest() throws Exception {
        commit(existing(OTHER, TEACHER, OTHER_ADVERT_ID, ExchangeRequestStatus.ACCEPTED, SLOT, LATER_DATE));

        ExchangeRequest created = manager.createRequest(validRequest(), STUDENT_MAIL);

        assertNotNull(requests.findRequestById(created.getId()));
    }

    @Test
    void createRequest_teacherOverlappingRequestNotAccepted_savesRequest() throws Exception {
        commit(existing(OTHER, TEACHER, OTHER_ADVERT_ID, ExchangeRequestStatus.WAITING, SLOT, LESSON_DATE));

        ExchangeRequest created = manager.createRequest(validRequest(), STUDENT_MAIL);

        assertNotNull(requests.findRequestById(created.getId()));
    }

    @Test
    void createRequest_requesterAcceptedExchangeOverlapping_savesRequest() throws Exception {
        commit(existing(STUDENT, OTHER, OTHER_ADVERT_ID, ExchangeRequestStatus.ACCEPTED, SLOT, LESSON_DATE));

        ExchangeRequest created = manager.createRequest(validRequest(), STUDENT_MAIL);

        assertNotNull(requests.findRequestById(created.getId()));
    }

    @Test
    void findCommitmentOverlaps_acceptedExchangesAsStudentAndAsTeacher_returnsOnlyOverlappingOnes() throws Exception {
        ExchangeRequest asStudent = existing(STUDENT, OTHER, OTHER_ADVERT_ID, ExchangeRequestStatus.ACCEPTED, new TimeSlot(Weekday.MONDAY, 14 * 60, 16 * 60), LESSON_DATE);
        ExchangeRequest asTeacher = existing(OTHER, STUDENT, OTHER_ADVERT_ID, ExchangeRequestStatus.ACCEPTED, new TimeSlot(Weekday.MONDAY, 17 * 60, 20 * 60), LESSON_DATE);
        commit(asStudent);
        commit(asTeacher);
        commit(existing(STUDENT, OTHER, ADVERT_ID, ExchangeRequestStatus.ACCEPTED, SLOT, LATER_DATE));
        commit(existing(STUDENT, OTHER, ADVERT_ID, ExchangeRequestStatus.WAITING, SLOT, LESSON_DATE));
        commit(existing(OTHER, TEACHER, OTHER_ADVERT_ID, ExchangeRequestStatus.ACCEPTED, SLOT, LESSON_DATE));

        List<ExchangeRequest> overlaps = manager.findCommitmentOverlaps(STUDENT_MAIL, SLOT, LESSON_DATE);

        assertEquals(Set.of(asStudent.getId(), asTeacher.getId()), overlaps.stream().map(ExchangeRequest::getId).collect(Collectors.toSet()));
    }

    @Test
    void findCommitmentOverlaps_noAcceptedExchanges_returnsEmptyList() throws Exception {
        assertTrue(manager.findCommitmentOverlaps(STUDENT_MAIL, SLOT, LESSON_DATE).isEmpty());
    }

    @Test
    void findCommitmentOverlaps_unknownUser_throwsNotAuthenticated() {
        AuthException thrown = assertThrows(AuthException.class, () -> manager.findCommitmentOverlaps("sconosciuto@b.it", SLOT, LESSON_DATE));

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
    }

    @Test
    void findCommitmentOverlaps_malformedDate_throwsInvalidRequest() {
        ExchangeRequestException thrown = assertThrows(ExchangeRequestException.class, () -> manager.findCommitmentOverlaps(STUDENT_MAIL, SLOT, "7 dicembre"));

        assertEquals(ExchangeRequestError.INVALID_REQUEST, thrown.getError());
    }

    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"WAITING", "INVALIDATED", "ACCEPTED"})
    void createRequest_openRequestOnSameAdvert_throwsOpenRequestExists(ExchangeRequestStatus status) {
        commit(existing(STUDENT, TEACHER, ADVERT_ID, status, SLOT, LATER_DATE));

        assertRejected(ExchangeRequestError.OPEN_REQUEST_EXISTS, validRequest());
    }

    @Test
    void createRequest_rejectedRequestOnSameAdvert_throwsRequestRejected() {
        commit(existing(STUDENT, TEACHER, ADVERT_ID, ExchangeRequestStatus.REJECTED, SLOT, LATER_DATE));

        assertRejected(ExchangeRequestError.REQUEST_REJECTED, validRequest());
    }

    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"RETREATED", "CANCELLED"})
    void createRequest_withdrawnOrCancelledRequestOnSameAdvert_savesNewRequest(ExchangeRequestStatus status) throws Exception {
        commit(existing(STUDENT, TEACHER, ADVERT_ID, status, SLOT, LATER_DATE));

        ExchangeRequest created = manager.createRequest(validRequest(), STUDENT_MAIL);

        assertNotNull(requests.findRequestById(created.getId()));
    }

    @Test
    void createRequest_concludedExchangeOnSameAdvert_savesNewRequest() throws Exception {
        commit(existing(STUDENT, TEACHER, ADVERT_ID, ExchangeRequestStatus.ACCEPTED, SLOT, CONCLUDED_DATE));

        ExchangeRequest created = manager.createRequest(validRequest(), STUDENT_MAIL);

        assertNotNull(requests.findRequestById(created.getId()));
    }

    @Test
    void createRequest_acceptedExchangeEndingNow_savesNewRequest() throws Exception {
        commit(existing(STUDENT, TEACHER, ADVERT_ID, ExchangeRequestStatus.ACCEPTED, SLOT, LESSON_DATE));
        manager = managerAt(LocalDateTime.of(2026, 12, 7, 18, 0));
        ExchangeRequest request = validRequest();
        request.setLessonDate(LATER_DATE);

        ExchangeRequest created = manager.createRequest(request, STUDENT_MAIL);

        assertNotNull(requests.findRequestById(created.getId()));
    }

    @Test
    void createRequest_requestsOfOtherStudentsOnSameAdvert_doNotBlock() throws Exception {
        commit(existing(OTHER, TEACHER, ADVERT_ID, ExchangeRequestStatus.WAITING, SLOT, LATER_DATE));
        commit(existing(OTHER, TEACHER, ADVERT_ID, ExchangeRequestStatus.REJECTED, SLOT, LATER_DATE));

        ExchangeRequest created = manager.createRequest(validRequest(), STUDENT_MAIL);

        assertNotNull(requests.findRequestById(created.getId()));
    }

    @Test
    void createRequest_openRequestOnAnotherAdvert_doesNotBlock() throws Exception {
        commit(existing(STUDENT, TEACHER, OTHER_ADVERT_ID, ExchangeRequestStatus.WAITING, SLOT, LATER_DATE));

        ExchangeRequest created = manager.createRequest(validRequest(), STUDENT_MAIL);

        assertNotNull(requests.findRequestById(created.getId()));
    }

    @Test
    void createRequest_secondRequestAfterSuccess_throwsOpenRequestExistsAndKeepsFirst() throws Exception {
        ExchangeRequest first = manager.createRequest(validRequest(), STUDENT_MAIL);

        assertRejected(ExchangeRequestError.OPEN_REQUEST_EXISTS, validRequest());

        assertEquals(Set.of(first.getId()), storedIds());
    }
}
