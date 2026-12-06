package it.unibo.chat;

import it.unibo.database.DatabaseCore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class ChatReadRepositoryTest {
    private static final String ANNA = "anna";
    private static final String LUCA = "luca";
    private static final String MARCO = "marco";

    private ChatReadRepository repository;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        repository = new ChatReadRepository();
    }
    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    @Test
    void findLastRead_savedRead_returnsItsInstant() {
        repository.saveLastRead(ANNA, LUCA, new Date(10));

        assertEquals(new Date(10), repository.findLastRead(ANNA, LUCA));
    }
    @Test
    void findLastRead_neverRead_returnsNull() {
        assertNull(repository.findLastRead(ANNA, LUCA));
    }
    @Test
    void findLastRead_readByTheOtherUser_returnsNull() {
        repository.saveLastRead(LUCA, ANNA, new Date(10));

        assertNull(repository.findLastRead(ANNA, LUCA));
    }
    @Test
    void findLastRead_readsOfOtherChats_areKeptApart() {
        repository.saveLastRead(ANNA, LUCA, new Date(10));
        repository.saveLastRead(ANNA, MARCO, new Date(20));

        assertEquals(new Date(10), repository.findLastRead(ANNA, LUCA));
        assertEquals(new Date(20), repository.findLastRead(ANNA, MARCO));
    }
    @Test
    void findLastRead_nullUsername_returnsNull() {
        repository.saveLastRead(ANNA, LUCA, new Date(10));

        assertNull(repository.findLastRead(null, LUCA));
        assertNull(repository.findLastRead(ANNA, null));
    }
    @Test
    void saveLastRead_secondRead_replacesTheFirst() {
        repository.saveLastRead(ANNA, LUCA, new Date(10));
        repository.saveLastRead(ANNA, LUCA, new Date(30));

        assertEquals(new Date(30), repository.findLastRead(ANNA, LUCA));
    }
    @Test
    void saveLastRead_missingArgument_throws() {
        assertThrows(IllegalArgumentException.class, () -> repository.saveLastRead(null, LUCA, new Date(10)));
        assertThrows(IllegalArgumentException.class, () -> repository.saveLastRead(ANNA, null, new Date(10)));
        assertThrows(IllegalArgumentException.class, () -> repository.saveLastRead(ANNA, LUCA, null));
    }
}
