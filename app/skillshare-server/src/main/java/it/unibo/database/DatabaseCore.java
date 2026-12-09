package it.unibo.database;

import org.mapdb.DB;
import org.mapdb.DBMaker;
import org.mapdb.Serializer;

import java.io.File;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ConcurrentNavigableMap;

/**
 * Gestore centralizzato del database MapDB.
 * <p>
 *    Implementa il pattern Singleton per garantire che un solo processo
 *    alla volta acceda al file {@link #DB_FILE_NAME}.
 *  </p>
 * <p>
 *    Il file è nella cartella {@code DATA_DIR}, se impostata, altrimenti nella cartella {@code app}
 *    del progetto ({@link DataPaths#appDir()}).
 * </p>
 */
public class DatabaseCore{
	private static final String DB_FILE_NAME = "progetto_sweng.db";
	private static DB db;
	private static boolean testMode = false;
	private static boolean transactionOpen = false; // modificato solo con il lock della classe

	/** Attiva la modalità test (Database in memoria RAM). */
	public static void enableTestMode(){
		testMode = true;
		close();
	}

	/**
	 * Disattiva la modalità test e torna al database su file.
	 */
	public static void disableTestMode(){
		testMode = false;
		close();
	}

	/**
	 * Restituisce l'istanza attiva del database.
	 * @implNote synchronized per prevenire accessi contemporanei da thread diversi.
	 */
	public static synchronized DB getDB(){
		if (db == null || db.isClosed()){
			DB newDb = null;
			try{
				if (testMode){
					newDb = DBMaker.memoryDB().transactionEnable().make();
				} else{
					String dataDir = System.getenv("DATA_DIR");
					String dbPath = DataPaths.appDir().resolve(DB_FILE_NAME).toString();

					if (dataDir != null && !dataDir.trim().isEmpty()){
						File dir = new File(dataDir);

						if (!dir.exists() && !dir.mkdirs())
							throw new IllegalStateException("Impossibile creare la directory: " + dataDir);

						dbPath = dataDir + (dataDir.endsWith(File.separator) ? "" : File.separator) + DB_FILE_NAME;
						System.out.println("MAPDB -> Avvio in modalità CLOUD. Percorso: " + dbPath);
					} else System.out.println("MAPDB -> Avvio in modalità LOCALE. Percorso: " + new File(dbPath).getAbsolutePath());
					newDb = DBMaker.fileDB(dbPath).transactionEnable().closeOnJvmShutdown().make();
				}
				for (CollectionName collection : CollectionName.values())
					createOrOpen(newDb, collection); // Le collezioni vengono create o aperte prima di ogni transazione
				for (SortedCollectionName collection : SortedCollectionName.values())
					createOrOpen(newDb, collection); // Anche quelle ordinate, prima di ogni transazione
				newDb.commit();
				db = newDb;        // Rende disponibile il DB solo dopo l'inizializzazione riuscita
			} catch (RuntimeException | Error e){
				if (newDb != null){
					try{
						newDb.close();
					} catch (RuntimeException | Error closeError){
						e.addSuppressed(closeError);
					}
				}
				throw e;
			}
		}
		return db;
	}

	/**
	 * Salva permanentemente le modifiche su disco.
	 * <p> Se una transazione è aperta da un altro thread, attende che termini. </p>
	 */
	public static synchronized void commit(){
		if (db != null && !db.isClosed())
			db.commit();
	}

	/**
	 * Restituisce una collezione del database.
	 * <p> Il DB viene richiesto a {@link #getDB()} a ogni chiamata. </p>
	 * @param collection collezione da aprire
	 * @param <V>        tipo dei valori della collezione
	 * @return la collezione, indicizzata per chiave testuale
	 */
	public static <V> ConcurrentMap<String, V> collection(CollectionName collection){
		return createOrOpen(getDB(), collection);
	}

	/**
	 * Restituisce una collezione ordinata del database.
	 * @param collection collezione da aprire
	 * @param <K>        <i>Key type</i>: tipo delle chiavi, quello del suo serializzatore ({@link SortedCollectionName#getKeySerializer()})
	 * @param <V>        <i>Value type</i>: tipo dei valori della collezione
	 * @return la collezione, ordinata per chiave come stabilisce il serializzatore
	 */
	public static <K, V> ConcurrentNavigableMap<K, V> sortedCollection(SortedCollectionName collection){
		return createOrOpen(getDB(), collection);
	}

    @SuppressWarnings("unchecked")
	private static <K, V> ConcurrentNavigableMap<K, V> createOrOpen(DB database, SortedCollectionName collection){
		return (ConcurrentNavigableMap<K, V>) database.treeMap(collection.getName(), collection.getKeySerializer(), Serializer.JAVA).createOrOpen();
	}

	private static <V> ConcurrentMap<String, V> createOrOpen(DB database, CollectionName collection){
		return database.hashMap(collection.getName(), Serializer.STRING, Serializer.JAVA).createOrOpen();
	}

	/** Chiude la connessione al database e libera il file. */
	public static void close(){
		if (db != null && !db.isClosed())
			db.close();
		db = null;
	}

	/**
	 * Esegue un'operazione in una transazione MapDB.
	 * Se l'operazione fallisce, tenta il rollback.
	 * <p> Va chiamato solo da {@link DatabaseTransactionRunner}. </p>
	 * @param operation operazione da eseguire
	 * @return risultato dell'operazione
	 * @throws IllegalStateException se una transazione è già aperta: le transazioni annidate non sono ammesse
	 * @throws E1                    se l'operazione fallisce, dopo il rollback
	 * @throws E2                    se l'operazione fallisce, dopo il rollback
	 * @implNote Il lock è rientrante: una transazione già aperta può essere solo di questo thread.
	 */
	static synchronized <T, E1 extends Exception, E2 extends Exception> T callInTransaction(Transactional<T, E1, E2> operation) throws E1, E2{
		if (transactionOpen)
			throw new IllegalStateException("Transazione già aperta: le transazioni annidate non sono ammesse");
		DB database = getDB();
		transactionOpen = true;
		try{
			T result = operation.execute();
			database.commit();
			return result;
		} catch (Exception | Error failure){
			try{
				database.rollback();
			} catch (RuntimeException | Error rollbackFailure){
				failure.addSuppressed(rollbackFailure);
			}
			throw failure;
		} finally{
			transactionOpen = false;
		}
	}
}