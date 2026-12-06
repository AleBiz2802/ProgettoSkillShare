package it.unibo.database;

import it.unibo.profile.StoredUser;
import it.unibo.profile.User;
import it.unibo.profile.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapdb.Serializer;

import java.io.IOException;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

public class DataBaseCoreTest{

	@BeforeEach
	void setUp(){
		DatabaseCore.enableTestMode();
	}

	@AfterEach
	void tearDown(){
		DatabaseCore.disableTestMode();
	}

	private ConcurrentMap<String, String> values(){
		return DatabaseCore.getDB().hashMap("transaction-test", Serializer.STRING, Serializer.STRING).createOrOpen();
	}

	@Test
	void callInTransaction_success_commitsChanges(){
		values(); // Initialize map before transaction

		DatabaseCore.callInTransaction(() -> values().put("key", "value"));
		// Close and reopen is unnecessary for this in-memory test.
		assertEquals("value", values().get("key"));
	}

	@Test
	void callInTransaction_failure_rollsBackChanges(){
		values();
		DatabaseCore.commit(); // Establish clean baseline

		assertThrows(IllegalStateException.class, () -> DatabaseCore.callInTransaction(() -> {
			values().put("key", "value");
			throw new IllegalStateException("Errore simulato");
		}));
		assertNull(values().get("key"));
	}

	@Test
	void callInTransaction_failure_preservesPreviousValues(){
		values().put("key", "original");
		DatabaseCore.commit();

		assertThrows(IllegalStateException.class, () -> DatabaseCore.callInTransaction(() -> {
			values().put("key", "modified");
			throw new IllegalStateException("Errore simulato");
		}));
		assertEquals("original", values().get("key"));
	}

	@Test
	void callInTransaction_nestedTransaction_throwsIllegalStateExceptionAndRollsBackChanges(){
		values();
		DatabaseCore.commit();
		assertThrows(IllegalStateException.class, () -> DatabaseCore.callInTransaction(() -> {
			values().put("outer", "value");
			return DatabaseCore.callInTransaction(() -> values().put("inner", "value"));
		}));
		assertNull(values().get("outer"));
		assertNull(values().get("inner"));
	}

	@Test
	void callInTransaction_afterNestedTransactionFailure_allowsNewTransaction(){
		values();
		DatabaseCore.commit();
		assertThrows( IllegalStateException.class, 					// ISE
				() -> DatabaseCore.callInTransaction(
						() -> DatabaseCore.callInTransaction(
								() -> values().put("inner", "value"))// Transazioni annidate
				)
		);
		DatabaseCore.callInTransaction(() -> values().put("key", "value"));
		// Dopo il fallimento della transazione annidata, è possibile eseguire una nuova transazione
		assertEquals("value", values().get("key"));
	}

	@Test
	void callInTransaction_checkedException_isRethrownAfterRollback(){
		values();
		DatabaseCore.commit();

		IOException thrown = assertThrows(IOException.class, () -> DatabaseCore.<Object, IOException, RuntimeException> callInTransaction(() -> {
			values().put("key", "value");
			throw new IOException("Errore simulato");
		}));
		assertEquals("Errore simulato", thrown.getMessage());
		assertNull(values().get("key"));
	}

	@Test
	void callInTransaction_firstWriteToCollectionRolledBack_collectionStillUsable(){
		assertThrows(IllegalStateException.class, () -> DatabaseCore.callInTransaction(() -> {
			DatabaseCore.collection(CollectionName.TAGS).put("key", "value");
			throw new IllegalStateException("Errore simulato");
		}));
		assertTrue(DatabaseCore.collection(CollectionName.TAGS).isEmpty());

		DatabaseCore.collection(CollectionName.TAGS).put("key", "value");
		assertEquals(1, DatabaseCore.collection(CollectionName.TAGS).size());
	}

	@Test
	void getDB_afterStartup_createsEveryCollection(){
		for (CollectionName collection : CollectionName.values())
			assertTrue(DatabaseCore.getDB().exists(collection.getName()), collection.getName());
	}

	@Test
	void getDB_afterStartup_createsEverySortedCollection(){
		for (SortedCollectionName collection : SortedCollectionName.values())
			assertTrue(DatabaseCore.getDB().exists(collection.getName()), collection.getName());
	}

	private static Object[] messageKey(){
		return new Object[]{"anna", "luca", 10L, "m-1"};
	}

	@Test
	void callInTransaction_firstWriteToSortedCollectionRolledBack_collectionStillUsable(){
		assertThrows(IllegalStateException.class, () -> DatabaseCore.callInTransaction(() -> {
			DatabaseCore.<Object[], String> sortedCollection(SortedCollectionName.CHAT_MESSAGES).put(messageKey(), "testo");
			throw new IllegalStateException("Errore simulato");
		}));
		assertTrue(DatabaseCore.sortedCollection(SortedCollectionName.CHAT_MESSAGES).isEmpty());

		DatabaseCore.<Object[], String> sortedCollection(SortedCollectionName.CHAT_MESSAGES).put(messageKey(), "testo");
		assertEquals(1, DatabaseCore.sortedCollection(SortedCollectionName.CHAT_MESSAGES).size());
	}

	@Test
	void concurrentTransactions_rollbackDoesNotAffectOtherTransaction() throws Exception{
		values();
		DatabaseCore.commit();

		CountDownLatch firstWriteDone = new CountDownLatch(1);
		CountDownLatch allowRollback = new CountDownLatch(1);
		CountDownLatch secondStarted = new CountDownLatch(1);
		AtomicReference<Throwable> unexpectedError = new AtomicReference<>();

		Thread first = new Thread(() -> {
			try{
				IllegalStateException error = assertThrows(IllegalStateException.class, () -> DatabaseCore.callInTransaction(() -> {
					values().put("first", "temporary");
					firstWriteDone.countDown();
					try{
						if (!allowRollback.await(5, TimeUnit.SECONDS)){
							throw new AssertionError("Timeout rollback");
						}
					} catch (InterruptedException e){
						Thread.currentThread().interrupt();
						throw new AssertionError(e);
					}
					throw new IllegalStateException("Errore simulato");
				}));
				assertEquals("Errore simulato", error.getMessage());
			} catch (Throwable e){
				unexpectedError.compareAndSet(null, e);
			}
		});
		User profile = new User("concurrent@test.it");
		profile.setUsername("concurrentUser");

		StoredUser user = new StoredUser(profile, "passwordHash");
		Thread second = new Thread(() -> {
			try{
				secondStarted.countDown();
				boolean saved = new DatabaseTransactionRunner().call(() -> new UserRepository().save(user));
				assertTrue(saved, "Registrazione non riuscita");
			} catch (Throwable e){
				unexpectedError.compareAndSet(null, e);
			}
		});
		first.start();
		try{
			assertTrue(firstWriteDone.await(5, TimeUnit.SECONDS));

			second.start();
			assertTrue(secondStarted.await(5, TimeUnit.SECONDS));
			// Attende che la registrazione tenti di acquisire il lock.
			long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
			while (second.getState() != Thread.State.BLOCKED && System.nanoTime() < deadline){
				Thread.sleep(10);
			}
			assertEquals(Thread.State.BLOCKED, second.getState(), "La registrazione non ha incontrato il lock");
			assertTrue(first.isAlive());
		} finally{
			allowRollback.countDown();
			first.join(5000);
			if (second.getState() != Thread.State.NEW){
				second.join(5000);
			}
		}
		assertFalse(first.isAlive());
		assertFalse(second.isAlive());
		assertNull(unexpectedError.get());

		// La prima transazione è stata annullata.
		assertNull(values().get("first"));
		// La registrazione concorrente è stata confermata.
		assertNotNull(new UserRepository().findByEmail("concurrent@test.it"));
	}

}