package it.unibo.database;

/**
 * È un {@link TransactionRunner} che esegue le operazioni nella transazione del database MapDB.
 * <p>In particolare è un <i>Adapter</i> che ha i <i>Manager</i> come client</p>
 * @see DatabaseCore#callInTransaction(Transactional)
 */
public class DatabaseTransactionRunner implements TransactionRunner {

    /**
     * {@inheritDoc}
     * @implNote Delega a {@link DatabaseCore#callInTransaction(Transactional)}.
     */
    @Override
    public <T, E1 extends Exception, E2 extends Exception> T call(Transactional<T, E1, E2> operation) throws E1, E2 {
        return DatabaseCore.callInTransaction(operation);
    }
}
