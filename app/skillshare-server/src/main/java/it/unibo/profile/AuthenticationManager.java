package it.unibo.profile;

/**
 * Gestisce la logica di autenticazione degli utenti.
 * <p>
 * Cerca l'utente tramite l'email e confronta la password fornita con l'hash memorizzato.
 * </p>
 *
 * @see AuthenticationInterface
 * @see PasswordHasher
 * @see AuthException
 */
public class AuthenticationManager {

    /** Repository utilizzato per accedere ai dati degli utenti. */
    private final AuthenticationInterface authRepository;

    /**
     * Costruisce un {@code AuthenticationManager} che utilizza il repository specificato.
     *
     * @param authRepository il repository tramite cui recuperare gli utenti: non deve essere {@code null}
     */
    AuthenticationManager(AuthenticationInterface authRepository) {
        this.authRepository = authRepository;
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
     * @throws AuthException con {@link AuthError#INVALID_CREDENTIALS} se l'utente non esiste o la password è errata
     * @implNote Utente inesistente e password errata producono lo stesso errore,
     * per non rivelare quali email sono registrate.
     */
    public Utente login(String email, String password) throws AuthException {
        if (email == null || email.isBlank() || password == null || password.isEmpty())
            throw new IllegalArgumentException("Email e password sono obbligatorie");

        StoredUser user = authRepository.trovaPerEmail(email);
        if(user == null || !PasswordHasher.verify(password.toCharArray(), user.getPasswordHash()))
            throw new AuthException(AuthError.INVALID_CREDENTIALS);

        return user.getProfile();
    }


/**Aggiorna lo stato del primoAccesso.
     *
     * @param email email da cercare
     */
    public void aggiornaPrimoAccesso(String email){
        authRepository.aggiornaPrimoAccesso(email,false);
    }

}