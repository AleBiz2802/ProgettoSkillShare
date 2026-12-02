package it.unibo.chat;

import it.unibo.adv.AdvRepository;
import it.unibo.adv.Advert;
import it.unibo.adv.AdvertStatus;
import it.unibo.adv.TimeSlot;
import it.unibo.adv.Weekday;
import it.unibo.database.DatabaseCore;
import it.unibo.exchange.ExchangeRequest;
import it.unibo.exchange.ExchangeRequestRepository;
import it.unibo.exchange.ExchangeRequestStatus;
import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import it.unibo.profile.StoredUser;
import it.unibo.profile.User;
import it.unibo.profile.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.List;
import java.util.Set;

import static it.unibo.exchange.ExchangeRequestStatus.ACCEPTED;
import static it.unibo.exchange.ExchangeRequestStatus.CANCELLED;
import static it.unibo.exchange.ExchangeRequestStatus.REJECTED;
import static it.unibo.exchange.ExchangeRequestStatus.RETREATED;
import static it.unibo.exchange.ExchangeRequestStatus.WAITING;
import static org.junit.jupiter.api.Assertions.*;

class ChatManagerTest {
    private static final String ANNA = "anna";
    private static final String ANNA_MAIL = "anna@b.it";
    private static final String LUCA = "luca";
    private static final String LUCA_MAIL = "luca@b.it";
    private static final String MARCO = "marco";
    private static final String MARCO_MAIL = "marco@b.it";

    // Il 7 dicembre 2026 e il 23 novembre 2026 sono lunedì
    private static final String LESSON_DATE = "2026-12-07";
    private static final String CONCLUDED_DATE = "2026-11-23";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 10, 0);
    private static final TimeSlot SLOT = new TimeSlot(Weekday.MONDAY, 15 * 60, 18 * 60);

    private ExchangeRequestRepository requests;
    private AdvRepository adverts;
    private UserRepository users;
    private ChatManager manager;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        requests = new ExchangeRequestRepository();
        adverts = new AdvRepository();
        users = new UserRepository();
        manager = new ChatManager(requests, adverts, users, Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
        registerUser(ANNA_MAIL, ANNA);
        registerUser(LUCA_MAIL, LUCA);
        registerUser(MARCO_MAIL, MARCO);
    }

    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    private void registerUser(String mail, String username) {
        User profile = new User(mail);
        profile.setUsername(username);
        users.save(new StoredUser(profile, "pwdHash"));
        users.updateProfile(mail, "", List.of());
    }

    private static Date at(long millis) {
        return new Date(millis);
    }

    private static Advert advert(String id, String author) {
        Advert advert = new Advert();
        advert.setId(id);
        advert.setAuthor(author);
        advert.setTitle("Annuncio " + id);
        advert.setAvailability(List.of(SLOT));
        return advert;
    }

    private void saveAdvert(String id, String author) {
        adverts.saveAdvert(advert(id, author));
    }

    private static ExchangeRequest request(String id, String advertId, String student, String teacher, ExchangeRequestStatus status, Date sentAt, Date updatedAt) {
        ExchangeRequest request = new ExchangeRequest();
        request.setId(id);
        request.setAdvertId(advertId);
        request.setStudentUsername(student);
        request.setTeacherUsername(teacher);
        request.setTimeSlot(SLOT);
        request.setLessonDate(LESSON_DATE);
        request.changeStatus(status, updatedAt);
        request.setSentAt(sentAt);
        return request;
    }

    private void save(ExchangeRequest... toSave) {
        for (ExchangeRequest request : toSave) {
            requests.saveRequest(request);
        }
    }

    private static List<String> advertIds(List<AdvertRequests> entries) {
        return entries.stream().map(entry -> entry.getAdvert().getId()).toList();
    }

    private static List<String> ids(List<ExchangeRequest> exchangeRequests) {
        return exchangeRequests.stream().map(ExchangeRequest::getId).toList();
    }

    private static List<String> usernames(List<ChatSummary> chats) {
        return chats.stream().map(ChatSummary::getUsername).toList();
    }

    @Test
    void getChat_noRequestsInCommon_throwsChatNotAvailable() {
        saveAdvert("adv-marco", MARCO);
        save(request("r-1", "adv-marco", ANNA, MARCO, WAITING, at(10), at(10)));

        ChatException thrown = assertThrows(ChatException.class, () -> manager.getChat(ANNA_MAIL, LUCA));
        assertEquals(ChatError.CHAT_NOT_AVAILABLE, thrown.getError());
    }
    @Test
    void getChat_unauthenticatedUser_throwsNotAuthenticated() {
        AuthException thrown = assertThrows(AuthException.class, () -> manager.getChat(null, LUCA));
        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
    }
    @Test
    void getChat_requestsInBothRoles_splitsLearningAndTeachingByRole() throws Exception {
        saveAdvert("adv-luca", LUCA);
        saveAdvert("adv-anna", ANNA);
        saveAdvert("adv-marco", MARCO);
        save(request("r-learn", "adv-luca", ANNA, LUCA, WAITING, at(10), at(10)),
                request("r-teach", "adv-anna", LUCA, ANNA, WAITING, at(20), at(20)),
                request("r-other", "adv-marco", ANNA, MARCO, WAITING, at(30), at(30)));

        ChatContent view = manager.getChat(ANNA_MAIL, LUCA);

        assertEquals(LUCA, view.getUsername());
        assertEquals(List.of("adv-luca"), advertIds(view.getLearning()));
        assertEquals("r-learn", view.getLearning().get(0).getOpenRequest().getId());
        assertEquals(List.of("adv-anna"), advertIds(view.getTeaching()));
        assertEquals("r-teach", view.getTeaching().get(0).getOpenRequest().getId());
    }
    @Test
    void getChat_openAndClosedRequestsOnSameAdvert_separatesOpenRequestAndOrdersOthersBySentAt() throws Exception {
        saveAdvert("adv-luca", LUCA);
        save(request("r-b", "adv-luca", ANNA, LUCA, WAITING, at(30), at(30)),
                request("r-a", "adv-luca", ANNA, LUCA, CANCELLED, at(20), at(25)),
                request("r-c", "adv-luca", ANNA, LUCA, RETREATED, at(10), at(15)));

        AdvertRequests entry = manager.getChat(ANNA_MAIL, LUCA).getLearning().get(0);

        assertEquals("r-b", entry.getOpenRequest().getId());
        assertEquals(List.of("r-c", "r-a"), ids(entry.getOtherRequests()));
    }
    @Test
    void getChat_onlyClosedRequests_hasNoOpenRequest() throws Exception {
        saveAdvert("adv-luca", LUCA);
        save(request("r-1", "adv-luca", ANNA, LUCA, REJECTED, at(10), at(10)));

        AdvertRequests entry = manager.getChat(ANNA_MAIL, LUCA).getLearning().get(0);

        assertNull(entry.getOpenRequest());
        assertEquals(List.of("r-1"), ids(entry.getOtherRequests()));
    }
    @Test
    void getChat_acceptedExchangeNotConcluded_isOpenRequest() throws Exception {
        saveAdvert("adv-luca", LUCA);
        save(request("r-1", "adv-luca", ANNA, LUCA, ACCEPTED, at(10), at(10)));

        AdvertRequests entry = manager.getChat(ANNA_MAIL, LUCA).getLearning().get(0);

        assertEquals("r-1", entry.getOpenRequest().getId());
        assertTrue(entry.getOtherRequests().isEmpty());
    }
    @Test
    void getChat_acceptedExchangeConcluded_isNotOpenRequest() throws Exception {
        saveAdvert("adv-luca", LUCA);
        ExchangeRequest concluded = request("r-1", "adv-luca", ANNA, LUCA, ACCEPTED, at(10), at(10));
        concluded.setLessonDate(CONCLUDED_DATE);
        save(concluded);

        AdvertRequests entry = manager.getChat(ANNA_MAIL, LUCA).getLearning().get(0);

        assertNull(entry.getOpenRequest());
        assertEquals(List.of("r-1"), ids(entry.getOtherRequests()));
    }
    @Test
    void getChat_removedAdvert_isIncludedWithItsRequests() throws Exception {
        saveAdvert("adv-luca", LUCA);
        adverts.removeAdvert(advert("adv-luca", LUCA));
        save(request("r-1", "adv-luca", ANNA, LUCA, RETREATED, at(10), at(10)));

        List<AdvertRequests> learning = manager.getChat(ANNA_MAIL, LUCA).getLearning();

        assertEquals(List.of("adv-luca"), advertIds(learning));
        assertEquals(AdvertStatus.REMOVED, learning.get(0).getAdvert().getStatus());
        assertEquals(List.of("r-1"), ids(learning.get(0).getOtherRequests()));
    }
    @Test
    void getChat_advertMissingFromArchive_isOmitted() throws Exception {
        saveAdvert("adv-luca", LUCA);
        save(request("r-1", "adv-luca", ANNA, LUCA, WAITING, at(10), at(10)),
                request("r-2", "adv-scomparso", ANNA, LUCA, WAITING, at(20), at(20)));

        assertEquals(List.of("adv-luca"), advertIds(manager.getChat(ANNA_MAIL, LUCA).getLearning()));
    }
    @Test
    void getChat_severalAdverts_openRequestFirstThenMostRecentUpdate() throws Exception {
        List.of("adv-1", "adv-2", "adv-3", "adv-4").forEach(id -> saveAdvert(id, LUCA));
        save(request("r-1a", "adv-1", ANNA, LUCA, RETREATED, at(1), at(40)),
                request("r-1b", "adv-1", ANNA, LUCA, CANCELLED, at(2), at(300)),
                request("r-2", "adv-2", ANNA, LUCA, WAITING, at(3), at(100)),
                request("r-3", "adv-3", ANNA, LUCA, RETREATED, at(4), at(200)),
                request("r-4", "adv-4", ANNA, LUCA, REJECTED, at(5), at(500)));

        List<AdvertRequests> learning = manager.getChat(ANNA_MAIL, LUCA).getLearning();

        assertEquals(List.of("adv-2", "adv-4", "adv-1", "adv-3"), advertIds(learning));
    }
    @Test
    void getChat_requestsWithoutUpdatedAt_areSortedLast() throws Exception {
        saveAdvert("adv-1", LUCA);
        saveAdvert("adv-2", LUCA);
        save(request("r-1", "adv-1", ANNA, LUCA, RETREATED, null, null),
                request("r-2", "adv-2", ANNA, LUCA, RETREATED, at(10), at(10)));

        assertEquals(List.of("adv-2", "adv-1"), advertIds(manager.getChat(ANNA_MAIL, LUCA).getLearning()));
    }
    @Test
    void getChats_noRequests_returnsEmptyList() throws Exception {
        assertTrue(manager.getChats(ANNA_MAIL).isEmpty());
    }
    @Test
    void getChats_unauthenticatedUser_throwsNotAuthenticated() {
        AuthException thrown = assertThrows(AuthException.class, () -> manager.getChats(null));

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
    }
    @Test
    void getChats_requestsInAnyRole_returnsOneChatPerUser() throws Exception {
        saveAdvert("adv-luca", LUCA);
        saveAdvert("adv-anna", ANNA);
        save(request("r-1", "adv-luca", ANNA, LUCA, WAITING, at(10), at(10)),
                request("r-2", "adv-luca", ANNA, LUCA, CANCELLED, at(5), at(5)),
                request("r-3", "adv-anna", MARCO, ANNA, WAITING, at(20), at(20)));

        List<ChatSummary> chats = manager.getChats(ANNA_MAIL);

        assertEquals(2, chats.size());
        assertEquals(Set.of(LUCA, MARCO), Set.copyOf(usernames(chats)));
    }
    @Test
    void getChats_severalChats_sortedByUsername() throws Exception {
        saveAdvert("adv-marco", MARCO);
        saveAdvert("adv-luca", LUCA);
        save(request("r-1", "adv-marco", ANNA, MARCO, WAITING, at(1), at(600)),
                request("r-2", "adv-luca", ANNA, LUCA, WAITING, at(2), at(100)));

        assertEquals(List.of(LUCA, MARCO), usernames(manager.getChats(ANNA_MAIL)));
    }
}
