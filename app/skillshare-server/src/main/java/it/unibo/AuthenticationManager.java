package it.unibo;

/**
 * Gestisce la logica di autenticazione degli utenti.
 * <p>
 * La classe si occupa di:
 * </p>
 * <ul>
 *   <li>verificare che l'email rispetti il formato richiesto;</li>
 *   <li>verificare che la password rispetti i requisiti minimi;</li>
 *   <li>verificare l'esistenza dell'utente nel database tramite l'email;</li>
 *   <li>confrontare la password fornita con l'hash memorizzato.</li>
 * </ul>
 *
 * @see AuthenticationInterface
 * @see CredentialValidator
 * @see PasswordHasher
 * @see AuthException
 */
public class AuthenticationManager {

    /** Repository utilizzato per accedere ai dati degli utenti. */
    private AuthenticationInterface authRepository;

    /**
     * Costruisce un {@code AuthenticationManager} che utilizza il repository specificato.
     *
     * @param authRepository il repository tramite cui verificare l'esistenza
     *                       degli utenti e recuperarne i dati; non deve essere {@code null}
     */
    AuthenticationManager(AuthenticationInterface authRepository) {
        this.authRepository = authRepository;
    }

    /**
     * Verifica se esiste un utente registrato con l'email specificata.
     *
     * @param email l'email dell'utente da cercare
     * @return {@code true} se l'utente esiste, {@code false} altrimenti
     */
    protected Boolean verifyUserExists(String email) {

        return authRepository.trovaPerEmail(email)!=null;
    }

    /**
     * Verifica le credenziali di un utente.
     * <p>
     * Il metodo esegue in ordine i seguenti controlli:
     * </p>
     * <ol>
     *   <li>validità del formato dell'email;</li>
     *   <li>rispetto dei requisiti minimi della password;</li>
     *   <li>esistenza dell'utente nel database;</li>
     *   <li>corrispondenza tra la password fornita e l'hash memorizzato.</li>
     * </ol>
     *
     * @param email    l'email dell'utente
     * @param password la password in chiaro fornita dall'utente
     * @return {@code true} se la password è corretta, {@code false} se è errata
     * @throws AuthException se l'email non è valida, se la password non rispetta
     *                       i requisiti oppure se l'utente non esiste
     */
    public Boolean verifyUserFields(String email, String password) throws AuthException {
        // Controllo email presente e con formato valido
        if (!CredentialValidator.validaEmail(email)) {
            throw new AuthException("Email non valida");
        }

        // Controllo password per rispetto dei requisiti minimi
        if (!CredentialValidator.validaPassword(password)) {
            throw new AuthException("Password non valida");
        }

        // Controllo esistenza utente nel database
        if (!verifyUserExists(email)) {
            throw new AuthException("Utente non esistente, registrati sulla piattaforma");
        }

        // Confronto della password con l'hash memorizzato
        return PasswordHasher.verify(password.toCharArray(),
                authRepository.trovaPerEmail(email).getPasswordHash());
    }
}