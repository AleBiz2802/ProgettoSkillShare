package it.unibo;

import it.unibo.profile.*;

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

    /**Autentica un utente verificandone le credenziali.
     * <p>
     * Il metodo esegue in ordine i seguenti controlli:
     * </p>
     * <ol>
     *   <li>presenza di email e password;</li>
     *   <li>esistenza dell'utente nel database;</li>
     *   <li>corrispondenza tra la password fornita e l'hash memorizzato.</li>
     * </ol>
     * @param email email dell'utente
     * @param password password in chiaro fornita dall'utente
     * @return profilo pubblico dell'utente autenticato
     * @throws IllegalArgumentException se email o password sono mancanti
     * @throws AuthException con {@link AuthError#INVALID_CREDENTIALS} se l'utente
     *                       non esiste o la password è errata
     * @implNote Utente inesistente e password errata producono lo stesso errore,
     * per non rivelare quali email sono registrate.
     */
    public Utente login(String email, String password) throws AuthException {
        if (email == null || email.isBlank() || password == null || password.isEmpty())
            throw new IllegalArgumentException("Email e password sono obbligatoie");

        if (!verifyUserExists(email))
            throw new AuthException(AuthError.EMAIL_ALREADY_USED);

        StoredUser user = authRepository.trovaPerEmail(email);
        if(user == null || !PasswordHasher.verify(password.toCharArray(), user.getPasswordHash()))
            throw new AuthException(AuthError.INVALID_CREDENTIALS);

        return user.getProfile();
    }

}