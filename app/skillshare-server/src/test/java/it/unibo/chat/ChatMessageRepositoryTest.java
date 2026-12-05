package it.unibo.chat;

import it.unibo.database.DatabaseCore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Date;
import java.util.List;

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
    void saveMessage_existingId_throwsAndKeepsTheStoredMessage() {
        repository.saveMessage(message("m-1", ANNA, LUCA, 10));

        assertThrows(IllegalArgumentException.class, () -> repository.saveMessage(message("m-1", LUCA, ANNA, 20)));

        assertEquals(text("m-1"), repository.findMessagesBetween(ANNA, LUCA).get(0).getText());
        assertEquals(1, repository.findMessagesBetween(ANNA, LUCA).size());
    }
    @Test
    void saveMessage_missingMessageOrId_throws() {
        assertThrows(IllegalArgumentException.class, () -> repository.saveMessage(null));
        assertThrows(IllegalArgumentException.class, () -> repository.saveMessage(message(null, ANNA, LUCA, 10)));
        assertThrows(IllegalArgumentException.class, () -> repository.saveMessage(message(" ", ANNA, LUCA, 10)));
    }
}
