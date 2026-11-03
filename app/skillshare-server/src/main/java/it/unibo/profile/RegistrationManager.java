package it.unibo.profile;

/**Gestisce la logica di registrazione degli utenti.
 * <p>
 *     Coordina la validazione delle credenziali, l'hash della password e il salvataggio
 *     dell'utente tramite {@link RegistrationExecutor}.
 * </p>
 */
public class RegistrationManager {

    private final RegistrationExecutor executor;

    /**
     * Crea il gestore della registrazione utilizzando il repository indicato.
     *
     * @param executor della registrazione utenti
     */
    public RegistrationManager(RegistrationExecutor executor) {
        this.executor = executor;
    }

    /**Registra un nuovo utente
     *
     * @param email email inserita dall'utente
     * @param password password inserita dall'utente
     * @return profilo dell'utente registrato
     * @throws IllegalArgumentException se email, username o password non rispettano il formato
     * @throws AuthException con {@link AuthError#EMAIL_ALREADY_USED} se l'email è già registrata
     */
        public Utente registra(String email, String password,String username) throws AuthException {
                if(!CredentialValidator.isValidEmail(email)) {       // Controllo email presente e con formato valido
            throw new IllegalArgumentException("Email non valida");
        }
        // Verifica il formato dello username
        if (!CredentialValidator.isValidUsername(username)) {
            throw new IllegalArgumentException("Username non conforme ai requisiti");
        }
        // Verifica che lo username non sia già utilizzato
        if(!CredentialValidator.isCompliantPassword(password)) { // Controllo password per rispetto dei requisiti minimi
            throw new IllegalArgumentException("Password non valida");
        }
        if (executor.usernameEsistente(username)) {
            throw new AuthException(AuthError.USERNAME_ALREADY_USED);
        }
        String passwordHash = PasswordHasher.hash(password.toCharArray());
        Utente profilo = new Utente(email);
        profilo.setUsername(username);
        StoredUser storedUser = new StoredUser(profilo, passwordHash);

        // Il controllo dell'email duplicata è atomico
        if(!executor.salva(storedUser)) {
            throw new AuthException(AuthError.EMAIL_ALREADY_USED);
        }
        // Recupera il profilo memorizzato, con email normalizzata
        StoredUser salvato = executor.trovaPerEmail(email);

        return salvato.getProfile();
    }
}