package it.unibo.profile;


import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;

/**
 * Implementazione server del servizio di autenticazione.
 * <p>Riceve le chiamate RPC dal client e delega la logica applicativa
 *  * alle classi dedicate, mantenendo la servlet semplice e funzionale.</p>
 */

public class AuthServiceImpl extends RemoteServiceServlet implements AuthService {

    private final RegistrationManager registrationManager;
    private final AuthenticationManager authenticationManager;

    /**Costruttore usato dal server.
     * <p>Crea il RegistrationManager con il repository usato per salvare gli utenti</p>
     */

    public AuthServiceImpl() {
        this.registrationManager = new RegistrationManager(new MapDBUserRepository());
        this.authenticationManager = new AuthenticationManager(new MapDBUserAuthRepository());
    }

    /**Gestisce la richiesta di registrazione ricevuta dal client.
     * @implNote delega direttamente a {@link RegistrationManager#registra(String, String)} la logica di registrazione.
     */
    @Override
    public Utente registra(String email, String password) throws AuthException {
        return registrationManager.registra(email, password);
    }

    /** Login non ancora implementato in questa task */
    @Override
    public Utente login(String email, String password) throws AuthException {
        throw new UnsupportedOperationException();
    }

    /** Logout non ancora implementato in questa task */
    @Override
    public void logout() throws AuthException {
        throw new UnsupportedOperationException();
    }
    /** Recupero dell'utente corrente non ancora implementato in questa task */
    @Override
    public Utente utenteCorrente() throws AuthException {
        throw new UnsupportedOperationException();
    }
}
