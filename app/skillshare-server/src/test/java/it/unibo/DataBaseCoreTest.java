package it.unibo;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import it.unibo.profile.RegistrationExecutor;
import it.unibo.profile.StoredUser;
import it.unibo.profile.Utente;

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
        return DatabaseCore.getDB().hashMap("transaction-test", Serializer.STRING, Serializer.STRING).createOrOpen();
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

        assertThrows(IllegalStateException.class, () -> DatabaseCore.runInTransaction(() -> {
            values().put("key", "value");
            throw new IllegalStateException("Errore simulato");
        }));

        assertNull(values().get("key"));
    }

    @Test
    void runInTransaction_failure_preservesPreviousValues() {
        values().put("key", "original");
        DatabaseCore.commit();

        assertThrows(IllegalStateException.class, () -> DatabaseCore.runInTransaction(() -> {
            values().put("key", "modified");
            throw new IllegalStateException("Errore simulato");
        }));

        assertEquals("original", values().get("key"));
    }


    @Test
    void concurrentTransactions_rollbackDoesNotAffectOtherTransaction() throws Exception {

        values();
        DatabaseCore.commit();

        CountDownLatch firstWriteDone = new CountDownLatch(1);
        CountDownLatch allowRollback = new CountDownLatch(1);
        CountDownLatch secondStarted = new CountDownLatch(1);

        AtomicReference<Throwable> unexpectedError = new AtomicReference<>();

        Thread first = new Thread(() -> {
            try {
                IllegalStateException error = assertThrows(IllegalStateException.class, () -> DatabaseCore.runInTransaction(() -> {
                    values().put("first", "temporary");
                    firstWriteDone.countDown();

                    try {
                        if (!allowRollback.await(5, TimeUnit.SECONDS)) {
                            throw new AssertionError("Timeout rollback");
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new AssertionError(e);
                    }

                    throw new IllegalStateException("Errore simulato");
                }));

                assertEquals("Errore simulato", error.getMessage());

            } catch (Throwable e) {
                unexpectedError.compareAndSet(null, e);
            }
        });

        Utente profile = new Utente("concurrent@test.it");
        profile.setUsername("concurrentUser");

        StoredUser user = new StoredUser(profile, "passwordHash");

        Thread second = new Thread(() -> {
            try {
                secondStarted.countDown();

                boolean saved = new RegistrationExecutor().salva(user);

                assertTrue(saved, "Registrazione non riuscita");

            } catch (Throwable e) {
                unexpectedError.compareAndSet(null, e);
            }
        });

        first.start();

        try {
            assertTrue(firstWriteDone.await(5, TimeUnit.SECONDS));

            second.start();
            assertTrue(secondStarted.await(5, TimeUnit.SECONDS));

            // Attende che la registrazione tenti di acquisire il lock.
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);

            while (second.getState() != Thread.State.BLOCKED && System.nanoTime() < deadline) {
                Thread.sleep(10);
            }

            assertEquals(Thread.State.BLOCKED, second.getState(), "La registrazione non ha incontrato il lock");

            assertTrue(first.isAlive());

        } finally {
            allowRollback.countDown();

            first.join(5000);

            if (second.getState() != Thread.State.NEW) {
                second.join(5000);
            }
        }

        assertFalse(first.isAlive());
        assertFalse(second.isAlive());
        assertNull(unexpectedError.get());

        // La prima transazione è stata annullata.
        assertNull(values().get("first"));

        // La registrazione concorrente è stata confermata.
        assertNotNull(new RegistrationExecutor().trovaPerEmail("concurrent@test.it"));
    }


}