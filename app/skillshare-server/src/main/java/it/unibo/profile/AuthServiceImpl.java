package it.unibo.profile;


import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**Implementazione server del servizio di autenticazione.
 * <p>
 *     Riceve le chiamate RPC dal client e delega la logica applicativa
 *     alle classi dedicate, mantenendo la servlet semplice e funzionale.
 * </p>
 */

public class AuthServiceImpl extends RemoteServiceServlet implements AuthService {
    private final AuthenticationManager authManager;
    private final RegistrationManager registrationManager;
    private final UserAuthRepository userRepository;

    /**Costruttore usato dal server.
     * <p>
     *     Crea il {@link RegistrationManager} con il repository usato per salvare gli utenti
     *     e l'{@link AuthenticationManager} con il repository usato per leggere gli utenti.
     * </p>
     */
    public AuthServiceImpl() {
        this.registrationManager = new RegistrationManager(new RegistrationExecutor());
        this.userRepository = new UserAuthRepository();
        this.authManager = new AuthenticationManager(userRepository);
    }

    /**Costruttore usato nei test.
     * <p> Permette di iniettare un AuthenticationManager, un RegistrationManager e uno UserAuthRepository mockati. </p>
     */
    AuthServiceImpl(RegistrationManager registrationManager, AuthenticationManager authenticationManager, UserAuthRepository userRepository){
        this.authManager = authenticationManager;
        this.registrationManager = registrationManager;
        this.userRepository = userRepository;
    }

    /**{@inheritDoc}
     * @implNote delega direttamente a {@link RegistrationManager#registra(String, String, String)} la logica di registrazione.
     */
    @Override
    public Utente register(String email, String password,String username) throws AuthException {
        return registrationManager.registra(email, password,username);
    }

    /**{@inheritDoc}
     * @implNote L'utente viene salvato in una nuova sessione: la sessione precedente viene invalidata, se esiste.
     */
    @Override
    public Utente login(String email, String password) throws AuthException {
        Utente utente = authManager.login(email, password);
        HttpServletRequest servletRequest = getThreadLocalRequest();
        HttpSession prevSession = servletRequest.getSession(false);
        if(prevSession != null)
            prevSession.invalidate(); // Invalida la sessione precedente se esiste
        UserSession.setEmail(servletRequest.getSession(true), utente.getEmail());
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
        return userRepository.getProfile(UserSession.getEmail(getThreadLocalRequest()));
    }

    @Override
    public void aggiornaPrimoAccesso() throws AuthException {
        String email = UserSession.getEmail(getThreadLocalRequest());
        if (email == null)
            throw new AuthException(AuthError.NOT_AUTHENTICATED);

        authManager.aggiornaPrimoAccesso(email);
    }
}