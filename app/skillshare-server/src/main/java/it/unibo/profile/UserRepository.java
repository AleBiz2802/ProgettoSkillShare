package it.unibo.profile;

/**
 * Definisce le operazioni per il salvataggio e la ricerca
 * degli utenti persistiti lato server.
 */

public interface UserRepository {

    /**
     * Salva un nuovo utente.
     *
     * @param utente utente da salvare
     * @return true se il salvatagio riesce, altrimenti false
     */
    boolean salva(StoredUser utente);

    /**
     * Cerca un utente tramite email.
     *
     * @param email email da cercare
     * @return utente trovato, oppure null se non esiste
     */
    StoredUser trovaPerEmail(String email);
}
