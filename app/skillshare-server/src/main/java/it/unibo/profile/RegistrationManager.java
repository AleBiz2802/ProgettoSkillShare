package it.unibo.profile;

/**
 * Gestisce la logica di registrazione degli utenti.
 *
 * Coordina la validazione delle credenziali, l'hash della password
 * e il salvataggio dell'utente tramite repository
 *
 */

public class RegistrationManager {

    private final RegistrationExecutor executor;

    /**
     * Crea il gestore della registrazione utilizzando il repository indicato.
     *
     * @param executor -> salvataggio utenti
     */
    public RegistrationManager(RegistrationExecutor executor) {
        this.executor = executor;
    }

    /**
     * Registra un nuovo utente
     *
     * @param email email inserita dall'utente
     * @param password password inserita dall'utente
     * @return profilo dell'utente registrato
     * @throws AuthException se i dati non sono validi o l'email è già utilizzata
     */

    public Utente registra(String email, String password) throws AuthException {

        /** Controllo email presente e con formato valido */
        if(!CredentialValidator.validaEmail(email)) {
            throw new AuthException("Email non valida");
        }

        /** Controllo password per rispetto dei requisiti minimi */
        if(!CredentialValidator.validaPassword(password)) {
            throw new AuthException("Password non valida");
        }

        /** Crea l'hash della password */
        String passwordHash = PasswordHasher.hash(password.toCharArray());

        /** Crea il profilo pubblico dell'utente */
        Utente profilo = new Utente(email);

        /** Crea l'oggetto che sarà salvato solo lato server */
        StoredUser storedUser = new StoredUser(profilo, passwordHash);

        /**
         * Il repository usa putIfAbsent, quindi il controllo
         * dell'email duplicata rimane atomico.
         */
        if(!executor.salva(storedUser)) {
            throw new AuthException("Email già utilizzata");
        }

        /** Recupera il profilo memorizzato, con email normalizzata */
        StoredUser salvato = executor.trovaPerEmail(email);

        return salvato.getProfile();
    }
}
