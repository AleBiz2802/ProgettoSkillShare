package it.unibo.chat;

import it.unibo.database.DatabaseCore;
import it.unibo.database.SortedCollectionName;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Date;
import java.util.List;
import java.util.concurrent.ConcurrentNavigableMap;

import static org.junit.jupiter.api.Assertions.*;

class ChatMessageRepositoryTest {
    private static final String ANNA = "anna";
    private static final String LUCA = "luca";
    private static final String MARCO = "marco";

    private ChatMessageRepository repository;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        repository = new ChatMessageRepository();
    }
    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    private static ChatMessage message(String id, String sender, String recipient, long sentAt) {
        return new ChatMessage(id, sender, recipient, text(id), new Date(sentAt));
    }
    private static String text(String id) {
        return "testo " + id;
    }
    private static List<String> ids(List<ChatMessage> messages) {
        return messages.stream().map(ChatMessage::getId).toList();
    }
    /** @return la collezione dei messaggi, per guardarla senza passare dalla repository */
    private static ConcurrentNavigableMap<Object[],ChatMessage> stored() {
        return DatabaseCore.sortedCollection(SortedCollectionName.CHAT_MESSAGES);
    }

    @Test
    void findMessagesBetween_messagesInBothDirections_returnsThemInSendingOrder() {
        repository.saveMessage(message("m-3", ANNA, LUCA, 30));
        repository.saveMessage(message("m-1", ANNA, LUCA, 10));
        repository.saveMessage(message("m-2", LUCA, ANNA, 20));

        assertEquals(List.of("m-1", "m-2", "m-3"), ids(repository.findMessagesBetween(ANNA, LUCA)));
    }
    @Test
    void findMessagesBetween_messagesOfOtherPairs_areExcluded() {
        repository.saveMessage(message("m-1", ANNA, LUCA, 10));

        repository.saveMessage(message("m-2", ANNA, MARCO, 20));
        repository.saveMessage(message("m-3", MARCO, LUCA, 30));

        assertEquals(List.of("m-1"), ids(repository.findMessagesBetween(ANNA, LUCA)));
    }
    @Test
    void findMessagesBetween_sameInstant_ordersById() {
        repository.saveMessage(message("m-b", ANNA, LUCA, 10));
        repository.saveMessage(message("m-a", LUCA, ANNA, 10));

        assertEquals(List.of("m-a", "m-b"), ids(repository.findMessagesBetween(ANNA, LUCA)));
    }
    @Test
    void findMessagesBetween_noMessages_returnsEmptyList() {
        assertTrue(repository.findMessagesBetween(ANNA, LUCA).isEmpty());
    }
    @Test
    void findMessagesBetween_nullUsername_returnsEmptyList() {
        repository.saveMessage(message("m-1", ANNA, LUCA, 10));

        assertTrue(repository.findMessagesBetween(null, LUCA).isEmpty());
        assertTrue(repository.findMessagesBetween(ANNA, null).isEmpty());
    }
    @Test
    void findLastMessageBetween_messagesInBothDirections_returnsTheLatest() {
        repository.saveMessage(message("m-2", LUCA, ANNA, 20));
        repository.saveMessage(message("m-3", ANNA, LUCA, 30));
        repository.saveMessage(message("m-1", ANNA, LUCA, 10));

        assertEquals("m-3", repository.findLastMessageBetween(ANNA, LUCA).getId());
        assertEquals("m-3", repository.findLastMessageBetween(LUCA, ANNA).getId());
    }
    @Test
    void findLastMessageBetween_messagesOfOtherPairs_areExcluded() {
        repository.saveMessage(message("m-1", ANNA, LUCA, 10));

        repository.saveMessage(message("m-2", ANNA, MARCO, 20));
        repository.saveMessage(message("m-3", MARCO, LUCA, 30));

        assertEquals("m-1", repository.findLastMessageBetween(ANNA, LUCA).getId());
    }
    @Test
    void findLastMessageBetween_sameInstant_returnsTheGreatestId() {
        repository.saveMessage(message("m-a", ANNA, LUCA, 10));
        repository.saveMessage(message("m-b", LUCA, ANNA, 10));

        assertEquals("m-b", repository.findLastMessageBetween(ANNA, LUCA).getId());
    }
    @Test
    void findLastMessageBetween_noMessages_returnsNull() {
        assertNull(repository.findLastMessageBetween(ANNA, LUCA));
    }
    @Test
    void findLastMessageBetween_pairWithoutMessagesAfterAnotherPair_returnsNull() {
        repository.saveMessage(message("m-1", ANNA, "bruno", 10));

        assertNull(repository.findLastMessageBetween(ANNA, "carlo"));
        assertNull(repository.findLastMessageBetween("arturo", "bruno"));
    }
    @Test
    void findLastMessageBetween_nullUsername_returnsNull() {
        repository.saveMessage(message("m-1", ANNA, LUCA, 10));

        assertNull(repository.findLastMessageBetween(null, LUCA));
        assertNull(repository.findLastMessageBetween(ANNA, null));
    }
    @Test
    void saveMessage_savedMessage_keepsAllItsFields() {
        repository.saveMessage(message("m-1", ANNA, LUCA, 10));

        ChatMessage stored = repository.findMessagesBetween(ANNA, LUCA).get(0);
        assertEquals("m-1", stored.getId());
        assertEquals(ANNA, stored.getSenderUsername());
        assertEquals(LUCA, stored.getRecipientUsername());
        assertEquals(text("m-1"), stored.getText());
        assertEquals(new Date(10), stored.getSentAt());
    }
    @Test
    void saveMessage_sameUsersInstantAndId_throwsAndKeepsTheStoredMessage() {
        repository.saveMessage(message("m-1", ANNA, LUCA, 10));

        assertThrows(IllegalArgumentException.class,
                () -> repository.saveMessage(new ChatMessage("m-1", LUCA, ANNA, "altro testo", new Date(10))));

        assertEquals(text("m-1"), repository.findMessagesBetween(ANNA, LUCA).get(0).getText());
        assertEquals(1, repository.findMessagesBetween(ANNA, LUCA).size());
    }
    @Test
    void saveMessage_missingMessageOrId_throws() {
        assertThrows(IllegalArgumentException.class, () -> repository.saveMessage(null));
        assertThrows(IllegalArgumentException.class, () -> repository.saveMessage(message(null, ANNA, LUCA, 10)));
        assertThrows(IllegalArgumentException.class, () -> repository.saveMessage(message(" ", ANNA, LUCA, 10)));
    }
    @Test
    void saveMessage_missingSenderRecipientOrInstant_throwsAndSavesNothing() {
        assertThrows(IllegalArgumentException.class, () -> repository.saveMessage(message("m-1", null, LUCA, 10)));
        assertThrows(IllegalArgumentException.class, () -> repository.saveMessage(message("m-2", ANNA, null, 10)));
        assertThrows(IllegalArgumentException.class, () -> repository.saveMessage(new ChatMessage("m-3", ANNA, LUCA, "testo", null)));

        assertTrue(stored().isEmpty());
    }
    @Test
    void findMessagesBetween_instantsWithDifferentDigitsAndSign_returnsThemInChronologicalOrder() {
        repository.saveMessage(message("m-e", ANNA, LUCA, 1_700_000_000_000L)); // istante realistico ~ 14 novembre 2023
        repository.saveMessage(message("m-f", ANNA, LUCA, 99_999_999_999_999L)); // istante lontanissimo ~ 5138
        repository.saveMessage(message("m-a", ANNA, LUCA, -5));
        repository.saveMessage(message("m-d", ANNA, LUCA, 10));
        repository.saveMessage(message("m-c", ANNA, LUCA, 9));
        repository.saveMessage(message("m-b", ANNA, LUCA, 0));

        assertEquals(List.of("m-a", "m-b", "m-c", "m-d", "m-e", "m-f"),
                ids(repository.findMessagesBetween(ANNA, LUCA)));
    }
    @Test
    void findMessagesBetween_usernameThatStartsLikeAnother_doesNotMixChats() {
        repository.saveMessage(message("m-1", ANNA, LUCA, 10));

        repository.saveMessage(message("m-2", ANNA, LUCA + "2", 20));
        repository.saveMessage(message("m-3", ANNA + "2", LUCA, 30));

        assertEquals(List.of("m-1"), ids(repository.findMessagesBetween(ANNA, LUCA)));
        assertEquals(List.of("m-2"), ids(repository.findMessagesBetween(ANNA, LUCA + "2")));
        assertEquals("m-1", repository.findLastMessageBetween(ANNA, LUCA).getId());
    }
    @Test
    void findMessagesSince_messagesFromTheInstant_returnsThemIncludingTheInstant() {
        repository.saveMessage(message("m-3", ANNA, LUCA, 30));
        repository.saveMessage(message("m-1", ANNA, LUCA, 10));
        repository.saveMessage(message("m-2", LUCA, ANNA, 20));

        assertEquals(List.of("m-2", "m-3"), ids(repository.findMessagesSince(ANNA, LUCA, new Date(20))));
        assertEquals(List.of("m-2", "m-3"), ids(repository.findMessagesSince(LUCA, ANNA, new Date(20))));
    }
    @Test
    void findMessagesSince_messagesOfOtherPairs_areExcluded() {
        repository.saveMessage(message("m-1", ANNA, LUCA, 20));

        repository.saveMessage(message("m-2", ANNA, MARCO, 30));
        repository.saveMessage(message("m-3", MARCO, LUCA, 40));

        assertEquals(List.of("m-1"), ids(repository.findMessagesSince(ANNA, LUCA, new Date(10))));
    }
    @Test
    void findMessagesSince_onlyOlderMessages_returnsEmptyList() {
        repository.saveMessage(message("m-1", ANNA, LUCA, 10));

        assertTrue(repository.findMessagesSince(ANNA, LUCA, new Date(11)).isEmpty());
    }
    @Test
    void findMessagesSince_sameInstant_ordersById() {
        repository.saveMessage(message("m-b", ANNA, LUCA, 10));
        repository.saveMessage(message("m-a", LUCA, ANNA, 10));

        assertEquals(List.of("m-a", "m-b"), ids(repository.findMessagesSince(ANNA, LUCA, new Date(10))));
    }
    @Test
    void hasMessageSentAfter_laterMessageOfTheSender_returnsTrue() {
        repository.saveMessage(message("m-1", LUCA, ANNA, 10));
        repository.saveMessage(message("m-2", LUCA, ANNA, 30));

        assertTrue(repository.hasMessageSentAfter(LUCA, ANNA, new Date(20)));
    }
    @Test
    void hasMessageSentAfter_messageAtTheInstant_returnsFalse() {
        repository.saveMessage(message("m-1", LUCA, ANNA, 20));

        assertFalse(repository.hasMessageSentAfter(LUCA, ANNA, new Date(20)));
        assertTrue(repository.hasMessageSentAfter(LUCA, ANNA, new Date(19)));
    }
    @Test
    void hasMessageSentAfter_laterMessageOfTheOtherUser_returnsFalse() {
        repository.saveMessage(message("m-1", ANNA, LUCA, 30));

        assertFalse(repository.hasMessageSentAfter(LUCA, ANNA, new Date(20)));
    }
    @Test
    void hasMessageSentAfter_laterMessageOfTheSenderToAnotherUser_returnsFalse() {
        repository.saveMessage(message("m-1", LUCA, MARCO, 30));

        assertFalse(repository.hasMessageSentAfter(LUCA, ANNA, new Date(20)));
    }
    @Test
    void hasMessageSentAfter_nullArgument_returnsFalse() {
        repository.saveMessage(message("m-1", LUCA, ANNA, 30));

        assertFalse(repository.hasMessageSentAfter(null, ANNA, new Date(0)));
        assertFalse(repository.hasMessageSentAfter(LUCA, null, new Date(0)));
        assertFalse(repository.hasMessageSentAfter(LUCA, ANNA, null));
    }
}
