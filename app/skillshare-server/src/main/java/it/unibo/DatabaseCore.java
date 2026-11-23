package it.unibo;

import org.mapdb.DB;
import org.mapdb.DBMaker;
import org.mapdb.Serializer;

import java.io.File;


/**
 * Gestore centralizzato del database MapDB.
 * Implementa il pattern Singleton per garantire che un solo processo
 * alla volta acceda al file progetto_sweng.db.
 */
public class DatabaseCore {

    private static DB db;
    private static boolean testMode = false;

    /**
     * Attiva la modalità test (Database in memoria RAM).
     */
    public static void enableTestMode() {
        testMode = true;
        close();
    }

    /**
     * Disattiva la modalità test e torna al database su file.
     */
    public static void disableTestMode() {
        testMode = false;
        close();
    }

    /**
     * Restituisce l'istanza attiva del database.
     * synchronized per prevenire accessi contemporanei da thread diversi.
     */


    public static synchronized DB getDB() {
        if (db == null || db.isClosed()) {
            DB newDb = null;

            try {
                if (testMode) {
                    newDb = DBMaker.memoryDB().transactionEnable().make();
                } else {
                    String dataDir = System.getenv("DATA_DIR");
                    String dbPath = "progetto_sweng.db";

                    if (dataDir != null && !dataDir.trim().isEmpty()) {
                        File dir = new File(dataDir);

                        if (!dir.exists() && !dir.mkdirs()) {
                            throw new IllegalStateException("Impossibile creare la directory: " + dataDir);
                        }

                        dbPath = dataDir + (dataDir.endsWith(File.separator) ? "" : File.separator) + "progetto_sweng.db";

                        System.out.println("MAPDB -> Avvio in modalità CLOUD. Percorso: " + dbPath);
                    } else {
                        System.out.println("MAPDB -> Avvio in modalità LOCALE.");
                    }

                    newDb = DBMaker.fileDB(dbPath).transactionEnable().closeOnJvmShutdown().make();
                }

                newDb.hashMap("adverts", Serializer.STRING, Serializer.JAVA).createOrOpen();

                newDb.hashMap("tags", Serializer.STRING, Serializer.JAVA).createOrOpen();

                newDb.hashMap("utenti", Serializer.STRING, Serializer.JAVA).createOrOpen();

                newDb.commit();

                // Rende disponibile il DB solo dopo l'inizializzazione riuscita
                db = newDb;

            } catch (RuntimeException | Error e) {
                if (newDb != null) {
                    try {
                        newDb.close();
                    } catch (RuntimeException | Error closeError) {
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
     */
    public static void commit() {
        if (db != null && !db.isClosed()) {
            db.commit();
        }
    }

    /**
     * Chiude la connessione al database e libera il file.
     */
    public static void close() {
        if (db != null && !db.isClosed()) {
            db.close();
        }
        db = null;
    }


    public static void runInTransaction(Runnable operation) {
        callInTransaction(() -> {
            operation.run();
            return null;
        });
    }


    @FunctionalInterface
    public interface TransactionOperation<T, E1 extends Exception, E2 extends Exception> {
        T run() throws E1, E2;
    }

    /**
     * Esegue un'operazione in una transazione MapDB.
     * Se l'operazione fallisce, tenta il rollback.
     *
     * @param operation operazione da eseguire
     * @return risultato dell'operazione
     */
    public static synchronized <T, E1 extends Exception, E2 extends Exception> T callInTransaction(TransactionOperation<T, E1, E2> operation) throws E1, E2 {

        DB database = getDB();

        try {
            T result = operation.run();
            database.commit();
            return result;
        } catch (Exception | Error failure) {
            try {
                database.rollback();
            } catch (RuntimeException | Error rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
            throw failure;
        }
    }

}