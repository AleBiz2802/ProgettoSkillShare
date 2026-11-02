package it.unibo.profile;


import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Implementazione server del servizio di autenticazione.
 * <p>
 *     Riceve le chiamate RPC dal client e delega la logica applicativa
 *     alle classi dedicate, mantenendo la servlet semplice e funzionale.
 * </p>
 */

public class AuthServiceImpl extends RemoteServiceServlet implements AuthService {
    private static final String SESSION_USER_KEY = "user";
    private final AuthenticationManager authManager;
    private final RegistrationManager registrationManager;

    /**Costruttore usato dal server.
     * <p>
     *     Crea il {@link RegistrationManager} con il repository usato per salvare gli utenti
     *     e l'{@link AuthenticationManager} con il repository usato per leggere gli utenti.
     * </p>
     */
    public AuthServiceImpl() {
        this.registrationManager = new RegistrationManager(new RegistrationExecutor());
        this.authManager = new AuthenticationManager(new UserAuthRepository());
    }

    /**Costruttore usato nei test.
     * <p> Permette di iniettare un AuthenticationManager e un RegistrationManager mockati. </p>
     */
    AuthServiceImpl(RegistrationManager registrationManager, AuthenticationManager authenticationManager){
        this.authManager = authenticationManager;
        this.registrationManager = registrationManager;
    }

    /**Gestisce la richiesta di registrazione ricevuta dal client.
     * @implNote delega direttamente a {@link RegistrationManager#registra(String, String)} la logica di registrazione.
     */
    @Override
    public Utente register(String email, String password,String username) throws AuthException {
        return registrationManager.registra(email, password,username);
    }

    /**{@inheritDoc}
     * @throws IllegalArgumentException {@inheritDoc}
     * @implNote L'utente viene salvato in una nuova sessione: la sessione precedente viene invalidata, se esiste.
     */
    @Override
    public Utente login(String email, String password) throws AuthException {
        Utente utente = authManager.login(email, password);
        HttpServletRequest servletRequest = getThreadLocalRequest();

        HttpSession prevSession = servletRequest.getSession(false);
        if(prevSession != null) prevSession.invalidate(); // Invalida la sessione precedente se esiste

        HttpSession newSession = servletRequest.getSession(true);
        newSession.setAttribute(SESSION_USER_KEY, utente);// Salva l'utente autenticato nella nuova sessione
        return utente;

    }

    /**{@inheritDoc} */
    @Override
    public void logout(){
        HttpSession session = getThreadLocalRequest().getSession(false);
        if(session != null) session.invalidate();
    }
    /**{@inheritDoc} */
    @Override
    public Utente currentUser(){
        HttpSession session = getThreadLocalRequest().getSession(false);
        return session == null ?
                null : (Utente) session.getAttribute(SESSION_USER_KEY);
    }

    @Override
    public void aggiornaPrimoAccesso() throws AuthException {
        HttpSession session = getThreadLocalRequest().getSession(false);
        if (session == null) {
        throw new AuthException(AuthError.NOT_AUTHENTICATED);
        }
        Utente utente = (Utente) session.getAttribute(SESSION_USER_KEY);

        if (utente == null) {
            throw new AuthException(AuthError.NOT_AUTHENTICATED);
        }

        authManager.aggiornaPrimoAccesso(utente.getEmail());
        utente.setPrimoAccesso(false);
        session.setAttribute(SESSION_USER_KEY, utente);
    }
}