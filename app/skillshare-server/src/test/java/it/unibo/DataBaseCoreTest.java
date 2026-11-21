package it.unibo;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapdb.Serializer;

import java.util.concurrent.ConcurrentMap;

import static org.junit.jupiter.api.Assertions.*;

public class DataBaseCoreTest {

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
    }

    @AfterEach
    void tearDown() {
        DatabaseCore.disableTestMode();
    }

    private ConcurrentMap<String, String> values() {
        return DatabaseCore.getDB()
                .hashMap("transaction-test",
                        Serializer.STRING,
                        Serializer.STRING)
                .createOrOpen();
    }

    @Test
    void runInTransaction_success_commitsChanges() {
        values(); // Initialize map before transaction

        DatabaseCore.runInTransaction(() -> {
            values().put("key", "value");
        });

        // Close and reopen is unnecessary for this in-memory test.
        assertEquals("value", values().get("key"));
    }

    @Test
    void runInTransaction_failure_rollsBackChanges() {
        values();
        DatabaseCore.commit(); // Establish clean baseline

        assertThrows(IllegalStateException.class, () ->
                DatabaseCore.runInTransaction(() -> {
                    values().put("key", "value");
                    throw new IllegalStateException("Errore simulato");
                })
        );

        assertNull(values().get("key"));
    }

    @Test
    void runInTransaction_failure_preservesPreviousValues() {
        values().put("key", "original");
        DatabaseCore.commit();

        assertThrows(IllegalStateException.class, () ->
                DatabaseCore.runInTransaction(() -> {
                    values().put("key", "modified");
                    throw new IllegalStateException("Errore simulato");
                })
        );

        assertEquals("original", values().get("key"));
    }
}