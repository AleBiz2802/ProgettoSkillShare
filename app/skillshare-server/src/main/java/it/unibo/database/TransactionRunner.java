package it.unibo.database;

/**
 * Esegue operazioni in una transazione.
 * <p> Le transazioni si aprono solo nei manager; i repository scrivono senza transazione né commit. </p>
 * @see Transactional
 * @see DatabaseTransactionRunner
 */
public interface TransactionRunner {

    /**
     * Esegue l'operazione in una transazione.
     * <p>
     * Se l'operazione termina senza errori la transazione viene confermata,
	 * altrimenti viene annullata e l'errore viene rilanciato.
     * </p>
     * @param operation operazione da eseguire
     * @param <T>       tipo del risultato
     * @param <E1>      prima eccezione controllata che l'operazione può lanciare
     * @param <E2>      seconda eccezione controllata che l'operazione può lanciare
     * @return il risultato dell'operazione
     * @throws E1 se l'operazione fallisce
     * @throws E2 se l'operazione fallisce
     */
    <T, E1 extends Exception, E2 extends Exception> T call(Transactional<T, E1, E2> operation) throws E1, E2;
}
