package it.unibo.database;

/**
 * Operazione da eseguire in una transazione.
 * <p> Le eccezioni dichiarate da {@link #execute()} sono quelle che la transazione rilancia dopo il rollback. </p>
 * @param <T>  tipo del risultato
 * @param <E1> prima eccezione controllata che l'operazione può lanciare
 * @param <E2> seconda eccezione controllata che l'operazione può lanciare
 * @see TransactionRunner
 */
@FunctionalInterface
public interface Transactional<T, E1 extends Exception, E2 extends Exception> {

    /**
     * Esegue l'operazione.
     * @return il risultato dell'operazione
     * @throws E1 se l'operazione fallisce
     * @throws E2 se l'operazione fallisce
     */
    T execute() throws E1, E2;
}
