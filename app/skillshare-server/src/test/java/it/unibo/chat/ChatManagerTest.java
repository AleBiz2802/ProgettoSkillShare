package it.unibo.chat;

import it.unibo.adv.AdvRepository;
import it.unibo.adv.Advert;
import it.unibo.adv.AdvertStatus;
import it.unibo.adv.TimeSlot;
import it.unibo.adv.Weekday;
import it.unibo.database.DatabaseCore;
import it.unibo.database.DatabaseTransactionRunner;
import it.unibo.exchange.ExchangeRequest;
import it.unibo.exchange.ExchangeRequestRepository;
import it.unibo.exchange.ExchangeRequestStatus;
import it.unibo.exchange.ExchangeRequestUpdate;
import it.unibo.exchange.UpdateReason;
import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import it.unibo.profile.StoredUser;
import it.unibo.profile.User;
import it.unibo.profile.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import static it.unibo.exchange.ExchangeRequestStatus.ACCEPTED;
import static it.unibo.exchange.ExchangeRequestStatus.REJECTED;
import static it.unibo.exchange.ExchangeRequestStatus.RETREATED;
import static it.unibo.exchange.ExchangeRequestStatus.WAITING;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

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
    private static final Date NOW_DATE = Date.from(NOW.toInstant(ZoneOffset.UTC));
    /** Attesa breve: nei test senza messaggi nuovi la chiamata termina alla scadenza */
    private static final Duration SHORT_WAIT = Duration.ofMillis(50);

    private ExchangeRequestRepository requests;
    private ChatMessageRepository messages;
    private ChatReadRepository reads;
    private AdvRepository adverts;
    private UserRepository users;
    private ChatEvents events;
    private ChatManager manager;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        requests = new ExchangeRequestRepository();
        messages = new ChatMessageRepository();
        reads = new ChatReadRepository();
        adverts = new AdvRepository();
        users = new UserRepository();
        events = spy(new ChatEvents());
        manager = managerWaiting(SHORT_WAIT);
        registerUser(ANNA_MAIL, ANNA);
        registerUser(LUCA_MAIL, LUCA);
        registerUser(MARCO_MAIL, MARCO);
        DatabaseCore.commit();  // I repository non fanno commit: la base di partenza va confermata qui
    }
    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    private ChatManager managerWaiting(Duration waitTimeout) {
        return new ChatManager(requests, messages, reads, adverts, users, new DatabaseTransactionRunner(), events, waitTimeout, Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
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
        // L'invio all'istante sentAt; poi, se lo stato non è in attesa o l'ultimo istante è diverso, un secondo aggiornamento
        request.record(new ExchangeRequestUpdate(sentAt, UpdateReason.SENT));
        if (status != WAITING) {
            UpdateReason reason = Arrays.stream(UpdateReason.values())
                    .filter(candidate -> candidate.getStatus() == status)
                    .findFirst()
                    .orElseThrow();
            request.record(new ExchangeRequestUpdate(updatedAt, reason));
        } else if (!Objects.equals(sentAt, updatedAt)) {
            request.record(new ExchangeRequestUpdate(updatedAt, UpdateReason.MODIFIED));
        }
        return request;
    }
    private void save(ExchangeRequest... toSave) {
        for (ExchangeRequest request : toSave) {
            requests.saveRequest(request);
        }
        DatabaseCore.commit();
    }
    private static ChatMessage message(String id, String sender, String recipient, long sentAt) {
        return new ChatMessage(id, sender, recipient, "testo " + id, at(sentAt));
    }
    private void save(ChatMessage... toSave) {
        for (ChatMessage message : toSave) {
            messages.saveMessage(message);
        }
        DatabaseCore.commit();
    }
    private static List<String> messageIds(List<ChatMessage> chatMessages) {
        return chatMessages.stream().map(ChatMessage::getId).toList();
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
    private static List<String> unreadUsernames(List<ChatSummary> chats) {
        return chats.stream().filter(ChatSummary::isUnread).map(ChatSummary::getUsername).toList();
    }
    private void saveRead(String reader, String other, long readAt) {
        reads.saveLastRead(reader, other, at(readAt));
        DatabaseCore.commit();
    }
    private void saveChatWithLuca() {
        saveAdvert("adv-luca", LUCA);
        save(request("r-1", "adv-luca", ANNA, LUCA, WAITING, at(1), at(1)));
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
                request("r-a", "adv-luca", ANNA, LUCA, REJECTED, at(20), at(25)),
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
                request("r-1b", "adv-1", ANNA, LUCA, REJECTED, at(2), at(300)),
                request("r-2", "adv-2", ANNA, LUCA, WAITING, at(3), at(100)),
                request("r-3", "adv-3", ANNA, LUCA, RETREATED, at(4), at(200)),
                request("r-4", "adv-4", ANNA, LUCA, REJECTED, at(5), at(500)));

        List<AdvertRequests> learning = manager.getChat(ANNA_MAIL, LUCA).getLearning();

        assertEquals(List.of("adv-2", "adv-4", "adv-1", "adv-3"), advertIds(learning));
    }
    @Test
    void getChat_requestsWithUpdatesWithoutInstant_areSortedLast() throws Exception {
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
                request("r-2", "adv-luca", ANNA, LUCA, REJECTED, at(5), at(5)),
                request("r-3", "adv-anna", MARCO, ANNA, WAITING, at(20), at(20)));

        List<ChatSummary> chats = manager.getChats(ANNA_MAIL);

        assertEquals(2, chats.size());
        assertEquals(Set.of(LUCA, MARCO), Set.copyOf(usernames(chats)));
    }
    @Test
    void getChats_severalChats_sortedByMostRecentLastMessage() throws Exception {
        saveAdvert("adv-marco", MARCO);
        saveAdvert("adv-luca", LUCA);
        save(request("r-1", "adv-marco", ANNA, MARCO, WAITING, at(1), at(1)),
                request("r-2", "adv-luca", ANNA, LUCA, WAITING, at(2), at(2)));
        save(message("m-marco", ANNA, MARCO, 300), message("m-luca", LUCA, ANNA, 700));

        assertEquals(List.of(LUCA, MARCO), usernames(manager.getChats(ANNA_MAIL)));
    }
    @Test
    void getChats_sameLastMessageInstant_sortedByUsername() throws Exception {
        saveAdvert("adv-marco", MARCO);
        saveAdvert("adv-luca", LUCA);
        save(request("r-1", "adv-marco", ANNA, MARCO, WAITING, at(1), at(1)),
                request("r-2", "adv-luca", ANNA, LUCA, WAITING, at(2), at(2)));
        save(message("m-marco", ANNA, MARCO, 100), message("m-luca", LUCA, ANNA, 100));

        assertEquals(List.of(LUCA, MARCO), usernames(manager.getChats(ANNA_MAIL)));
    }
    @Test
    void getChats_chatWithoutMessages_isSortedLast() throws Exception {
        saveAdvert("adv-luca", LUCA);
        saveAdvert("adv-marco", MARCO);
        save(request("r-1", "adv-luca", ANNA, LUCA, WAITING, at(1), at(1)),
                request("r-2", "adv-marco", ANNA, MARCO, WAITING, at(2), at(2)));
        save(message("m-marco", ANNA, MARCO, 100));

        assertEquals(List.of(MARCO, LUCA), usernames(manager.getChats(ANNA_MAIL)));
    }
    @Test
    void getChats_neverReadChat_isUnread() throws Exception {
        saveChatWithLuca();

        assertEquals(List.of(LUCA), unreadUsernames(manager.getChats(ANNA_MAIL)));
    }
    @Test
    void getChats_activityBeforeLastRead_isRead() throws Exception {
        saveChatWithLuca();
        save(message("m-1", LUCA, ANNA, 10));
        saveRead(ANNA, LUCA, 100);

        assertTrue(unreadUsernames(manager.getChats(ANNA_MAIL)).isEmpty());
    }
    @Test
    void getChats_messageFromOtherUserAfterLastRead_isUnread() throws Exception {
        saveChatWithLuca();
        saveRead(ANNA, LUCA, 100);
        save(message("m-1", LUCA, ANNA, 200));

        assertEquals(List.of(LUCA), unreadUsernames(manager.getChats(ANNA_MAIL)));
    }
    @Test
    void getChats_messageAtLastReadInstant_isRead() throws Exception {
        saveChatWithLuca();
        save(message("m-1", LUCA, ANNA, 100));
        saveRead(ANNA, LUCA, 100);

        assertTrue(unreadUsernames(manager.getChats(ANNA_MAIL)).isEmpty());
    }
    @Test
    void getChats_ownMessageAfterLastRead_isRead() throws Exception {
        saveChatWithLuca();
        saveRead(ANNA, LUCA, 100);
        save(message("m-1", ANNA, LUCA, 200));

        assertTrue(unreadUsernames(manager.getChats(ANNA_MAIL)).isEmpty());
    }
    @Test
    void getChats_severalChats_flagsOnlyTheUnreadOnes() throws Exception {
        saveAdvert("adv-luca", LUCA);
        saveAdvert("adv-marco", MARCO);
        save(request("r-1", "adv-luca", ANNA, LUCA, WAITING, at(1), at(1)),
                request("r-2", "adv-marco", ANNA, MARCO, WAITING, at(2), at(2)));
        saveRead(ANNA, LUCA, 100);

        assertEquals(List.of(MARCO), unreadUsernames(manager.getChats(ANNA_MAIL)));
    }
    @Test
    void markRead_validChat_savesCurrentInstantAsLastRead() throws Exception {
        saveChatWithLuca();
        saveRead(ANNA, LUCA, 5);

        manager.markRead(ANNA_MAIL, LUCA);

        assertEquals(NOW_DATE, reads.findLastRead(ANNA, LUCA));
    }
    @Test
    void markRead_unreadChat_makesItRead() throws Exception {
        saveChatWithLuca();
        save(message("m-1", LUCA, ANNA, 10));
        assertEquals(List.of(LUCA), unreadUsernames(manager.getChats(ANNA_MAIL)));

        manager.markRead(ANNA_MAIL, LUCA);

        assertTrue(unreadUsernames(manager.getChats(ANNA_MAIL)).isEmpty());
    }
    @Test
    void markRead_validChat_notifiesReader() throws Exception {
        saveChatWithLuca();

        manager.markRead(ANNA_MAIL, LUCA);

        verify(events).notifyUsers(ANNA);
    }
    @Test
    void markRead_noRequestsBetweenUsers_throwsChatNotAvailableAndSavesNothing() {
        saveAdvert("adv-marco", MARCO);
        save(request("r-1", "adv-marco", ANNA, MARCO, WAITING, at(1), at(1)));

        ChatException thrown = assertThrows(ChatException.class, () -> manager.markRead(ANNA_MAIL, LUCA));

        assertEquals(ChatError.CHAT_NOT_AVAILABLE, thrown.getError());
        assertNull(reads.findLastRead(ANNA, LUCA));
        verifyNoInteractions(events);
    }
    @Test
    void markRead_nullUsername_throwsChatNotAvailable() {
        saveChatWithLuca();

        ChatException thrown = assertThrows(ChatException.class, () -> manager.markRead(ANNA_MAIL, null));

        assertEquals(ChatError.CHAT_NOT_AVAILABLE, thrown.getError());
        verifyNoInteractions(events);
    }
    @Test
    void markRead_unauthenticatedUser_throwsNotAuthenticated() {
        AuthException thrown = assertThrows(AuthException.class, () -> manager.markRead(null, LUCA));

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
    }
    @Test
    void sendMessage_validText_returnsTrimmedMessageFromSender() throws Exception {
        saveChatWithLuca();
        ChatMessage sent = manager.sendMessage(ANNA_MAIL, LUCA, "  Ciao Luca \n");

        assertFalse(sent.getId().isBlank());
        assertEquals(ANNA, sent.getSenderUsername());
        assertEquals(LUCA, sent.getRecipientUsername());
        assertEquals("Ciao Luca", sent.getText());
        assertEquals(NOW_DATE, sent.getSentAt());
    }
    @Test
    void sendMessage_validText_savesMessageInChatAndCommits() throws Exception {
        saveChatWithLuca();
        ChatMessage sent = manager.sendMessage(ANNA_MAIL, LUCA, "Ciao");
        DatabaseCore.getDB().rollback();

        assertEquals(List.of(sent.getId()), messageIds(messages.findMessagesBetween(LUCA, ANNA)));
    }
    @Test
    void sendMessage_validText_notifiesSenderAndRecipient() throws Exception {
        saveChatWithLuca();
        manager.sendMessage(ANNA_MAIL, LUCA, "Ciao");

        verify(events).notifyUsers(ANNA, LUCA);
    }
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "\t\n "})
    void sendMessage_emptyText_throwsMessageEmptyAndSavesNothing(String text) {
        saveChatWithLuca();

        ChatException thrown = assertThrows(ChatException.class, () -> manager.sendMessage(ANNA_MAIL, LUCA, text));

        assertEquals(ChatError.MESSAGE_EMPTY, thrown.getError());
        assertTrue(messages.findMessagesBetween(ANNA, LUCA).isEmpty());
        verifyNoInteractions(events);
    }
    @Test
    void sendMessage_noRequestsBetweenUsers_throwsChatNotAvailableAndSavesNothing() {
        saveAdvert("adv-marco", MARCO);
        save(request("r-1", "adv-marco", ANNA, MARCO, WAITING, at(1), at(1))); // Anna ha una richiesta con qualcuno

        ChatException thrown = assertThrows(ChatException.class, () -> manager.sendMessage(ANNA_MAIL, LUCA, "Ciao"));

        assertEquals(ChatError.CHAT_NOT_AVAILABLE, thrown.getError());
        assertTrue(messages.findMessagesBetween(ANNA, LUCA).isEmpty());
        verifyNoInteractions(events);
    }
    @Test
    void sendMessage_nullUser_throwsNotAuthenticated() {
        AuthException thrown = assertThrows(AuthException.class, () -> manager.sendMessage(null, LUCA, "Ciao"));

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
    }
    @Test
    void waitForUpdates_nullSince_returnsAllMessagesOfThePairAtOnceWithReadInstant() throws Exception {
        saveChatWithLuca();
        save(message("m-2", LUCA, ANNA, 20), message("m-1", ANNA, LUCA, 10), message("m-other", ANNA, MARCO, 15));

        ChatUpdate update = manager.waitForUpdates(ANNA_MAIL, LUCA, null);

        assertEquals(List.of("m-1", "m-2"), messageIds(update.getMessages()));
        assertEquals(NOW_DATE, update.getSince());
    }
    @Test
    void waitForUpdates_nullSinceWithoutMessages_returnsEmptyUpdateAtOnce() throws Exception {
        saveChatWithLuca();
        ChatUpdate update = manager.waitForUpdates(ANNA_MAIL, LUCA, null);

        assertTrue(update.getMessages().isEmpty());
        assertEquals(NOW_DATE, update.getSince());
    }
    @Test
    void waitForUpdates_sinceWithNewerMessages_returnsMessagesNotBeforeSince() throws Exception {
        saveChatWithLuca();
        save(
                message("m-10", ANNA, LUCA, 10),
                message("m-20", LUCA, ANNA, 20),
                message("m-30", ANNA, LUCA, 30)
        );
        ChatUpdate update = manager.waitForUpdates(ANNA_MAIL, LUCA, at(20));

        assertEquals(List.of("m-20", "m-30"), messageIds(update.getMessages()));
        assertEquals(NOW_DATE, update.getSince());
    }
    @Test
    void waitForUpdates_noNewMessagesUntilTimeout_returnsNull() throws Exception {
        saveChatWithLuca();
        save(message("m-10", ANNA, LUCA, 10));

        assertNull(manager.waitForUpdates(ANNA_MAIL, LUCA, at(20)));
    }
    @Test
    void waitForUpdates_otherUserHasNoRequestsWithUser_throwsChatNotAvailable() {
        saveAdvert("adv-marco", MARCO);
        save(request("r-1", "adv-marco", ANNA, MARCO, WAITING, at(1), at(1)));

        ChatException thrown = assertThrows(ChatException.class, () -> manager.waitForUpdates(ANNA_MAIL, LUCA, null));

        assertEquals(ChatError.CHAT_NOT_AVAILABLE, thrown.getError());
    }
    @Test
    void waitForUpdates_unauthenticatedUser_throwsNotAuthenticated() {
        AuthException thrown = assertThrows(AuthException.class, () -> manager.waitForUpdates(null, LUCA, null));

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
    }
    @Test
    void waitForUpdates_nullUsernameAndNullSince_returnsAtOnceWithoutMessages() throws Exception {
        saveChatWithLuca();
        save(message("m-1", LUCA, ANNA, 10));

        ChatUpdate update = manager.waitForUpdates(ANNA_MAIL, null, null);

        assertTrue(update.getMessages().isEmpty());
        assertEquals(NOW_DATE, update.getSince());
    }
    @Test
    void waitForUpdates_nullUsernameWithoutNews_returnsNullAtTimeout() throws Exception {
        saveChatWithLuca();

        assertNull(manager.waitForUpdates(ANNA_MAIL, null, at(1000)));
    }
    @Test
    void waitForUpdates_readNotBeforeSince_returnsAtOnce() throws Exception {
        saveChatWithLuca();
        saveRead(ANNA, LUCA, 1000);

        ChatUpdate update = manager.waitForUpdates(ANNA_MAIL, LUCA, at(1000));

        assertNotNull(update);
        assertTrue(update.getMessages().isEmpty());
    }
    @Test
    void waitForUpdates_neverReadChat_flagsUnread() throws Exception {
        saveChatWithLuca();

        assertTrue(manager.waitForUpdates(ANNA_MAIL, LUCA, null).isUnread());
    }
    @Test
    void waitForUpdates_otherChatUnread_flagsUnreadWithTheOpenChatRead() throws Exception {
        saveAdvert("adv-luca", LUCA);
        saveAdvert("adv-marco", MARCO);
        save(request("r-1", "adv-luca", ANNA, LUCA, WAITING, at(1), at(1)),
                request("r-2", "adv-marco", ANNA, MARCO, WAITING, at(2), at(2)));
        saveRead(ANNA, LUCA, 100);

        assertTrue(manager.waitForUpdates(ANNA_MAIL, LUCA, null).isUnread());
    }
}
