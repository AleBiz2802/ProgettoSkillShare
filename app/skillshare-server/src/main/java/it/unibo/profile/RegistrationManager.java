package it.unibo.profile;

import it.unibo.DatabaseCore;

/**Gestisce la logica di registrazione degli utenti.
 * <p>
 *     Coordina la validazione delle credenziali, l'hash della password e il salvataggio
 *     dell'utente tramite {@link RegistrationExecutor}.
 * </p>
 */
public class RegistrationManager {

    private final RegistrationExecutor executor;

    /**Crea il gestore della registrazione utilizzando il repository indicato.
     * @param executor della registrazione utenti
     */
    public RegistrationManager(RegistrationExecutor executor){
        this.executor = executor;
    }

    /**Registra un nuovo utente
     * @param email email inserita dall'utente
     * @param password password inserita dall'utente
     * @return profilo dell'utente registrato
     * @throws AuthException con i segueni errori:
     * <ul>
     *     <li>{@link AuthError#INVALID_EMAIL} se l'email non è conforme a {@link CredentialValidator#isValidEmail(String)}</li>
     *     <li>{@link AuthError#INVALID_USERNAME} se lo username non è conforme a {@link CredentialValidator#isValidUsername(String)}</li>
     *     <li>{@link AuthError#INVALID_PASSWORD} se la password non è conforme a {@link CredentialValidator#isCompliantPassword(String)}</li>
     *     <li>{@link AuthError#USERNAME_ALREADY_USED} se lo username è già registrato</li>
     *     <li>{@link AuthError#EMAIL_ALREADY_USED} se l'email è già registrata</li>
     * </ul>
     */
    public Utente registra(String email, String password, String username)
            throws AuthException {

        if (!CredentialValidator.isValidEmail(email))
            throw new AuthException(AuthError.INVALID_EMAIL);

        if (!CredentialValidator.isValidUsername(username))
            throw new AuthException(AuthError.INVALID_USERNAME);

        if (!CredentialValidator.isCompliantPassword(password))
            throw new AuthException(AuthError.INVALID_PASSWORD);

        String passwordHash = PasswordHasher.hash(password.toCharArray());
        Utente profilo = new Utente(email);
        profilo.setUsername(username);
        StoredUser storedUser = new StoredUser(profilo, passwordHash);

        synchronized (DatabaseCore.class) {
            if (executor.usernameEsistente(username))
                throw new AuthException(AuthError.USERNAME_ALREADY_USED);

            if (!executor.salva(storedUser))
                throw new AuthException(AuthError.EMAIL_ALREADY_USED);

            return executor.trovaPerEmail(email).getProfile();
        }
    }
}