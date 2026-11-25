package it.unibo.profile;

/**Accesso in lettura agli utenti registrati.
 * <p>Usato da {@link AuthenticationManager} per recuperare l'utente durante il login
 * e da chi deve verificare l'autenticazione dell'utente in sessione.</p>
 */
public interface AuthenticationInterface {

    /**Cerca un utente tramite email.
     * <p>L'email viene normalizzata (spazi iniziali e finali rimossi, minuscolo) prima della ricerca.</p>
     *
     * @param email email da cercare
     * @return l'<b>utente</b> trovato, <br> <b>null</b> se non esiste o se {@code email} è {@code null} o vuota
     */
    StoredUser findByEmail(String email);

    /**Recupera il profilo di un utente autenticato tramite email.
     * @param email email dell'utente, normalizzata come in {@link #findByEmail(String)}
     * @return il profilo dell'utente
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se {@code email} è {@code null}, vuota o l'utente non esiste
     */
    User requireProfile(String email) throws AuthException;

/**Aggiorna lo stato del primoAccesso.
     *
     * @param email email da cercare
     * @param firstAccess stato nuovo dell'accesso
     */
    void updateFirstAccess(String email, boolean firstAccess) throws AuthException;

    /**
     * Torna i dati pubblici di un utente
     * @param username la username dell'utente da cercare
     */
    User findByUsername(String username);
}