package it.unibo.profile;

/**
 * Interfaccia che definisce le operazioni di autenticazione degli utenti.
 * <p>
 * Estende {@link UserRepository}, ereditandone tutte le operazioni di accesso
 * e gestione dei dati utente, e aggiunge la verifica dell'esistenza di un
 * utente tramite il suo identificativo.
 * </p>
 *
 * @see UserRepository
 */
public interface AuthenticationInterface extends UserRepository {

    /**
     * Verifica se esiste già un utente registrato con l'identificativo fornito.
     *
     * @param e l'identificativo dell'utente da cercare (ad esempio l'indirizzo
     *          email); non dovrebbe essere {@code null}
     * @return {@code true} se esiste un utente associato all'identificativo
     *         specificato, {@code false} altrimenti
     */
    boolean checkIfExists(String e);
}