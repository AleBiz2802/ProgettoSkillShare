package it.unibo.profile;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;
import it.unibo.database.DatabaseTransactionRunner;
import it.unibo.database.TransactionRunner;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Implementazione server del servizio di autenticazione.
 * <p>
 * Riceve le chiamate RPC dal client e delega la logica applicativa
 * alle classi dedicate, mantenendo la servlet semplice e funzionale.
 * </p>
 */

public class AuthServiceImpl extends RemoteServiceServlet implements AuthService{
	private final AuthenticationManager authManager;
	private final RegistrationManager registrationManager;
	private final UserRepository userRepository;

	/**
	 * Costruttore usato dal server.
	 * <p>
	 * Crea il {@link RegistrationManager} e l'{@link AuthenticationManager}
	 * con lo stesso {@link UserRepository}, usato anche per leggere il profilo dell'utente in sessione,
	 * e con lo stesso {@link DatabaseTransactionRunner}.
	 * </p>
	 */
	public AuthServiceImpl(){
		TransactionRunner transactions = new DatabaseTransactionRunner();
		this.userRepository = new UserRepository();
		this.registrationManager = new RegistrationManager(userRepository, transactions);
		this.authManager = new AuthenticationManager(userRepository, transactions);
	}

	/**
	 * Costruttore usato nei test.
	 * <p> Permette di iniettare un AuthenticationManager, un RegistrationManager e uno UserRepository mockati. </p>
	 */
	AuthServiceImpl(RegistrationManager registrationManager, AuthenticationManager authenticationManager, UserRepository userRepository){
		this.authManager = authenticationManager;
		this.registrationManager = registrationManager;
		this.userRepository = userRepository;
	}

	/**
	 * {@inheritDoc}
	 * @implNote delega direttamente a {@link RegistrationManager#register(String, String, String)} la logica di registrazione.
	 */
	@Override
	public User register(String email, String password, String username) throws AuthException{
		return registrationManager.register(email, password, username);
	}

	/**
	 * {@inheritDoc}
	 * @implNote L'utente viene salvato in una nuova sessione: la sessione precedente viene invalidata, se esiste.
	 */
	@Override
	public User login(String email, String password) throws AuthException{
		User user = authManager.login(email, password);
		HttpServletRequest servletRequest = getThreadLocalRequest();
		HttpSession prevSession = servletRequest.getSession(false);
		if (prevSession != null) prevSession.invalidate(); // Invalida la sessione precedente se esiste
		UserSession.setEmail(servletRequest.getSession(true), user.getEmail());
		return user;
	}

	/** {@inheritDoc} */
	@Override
	public void logout(){
		HttpSession session = getThreadLocalRequest().getSession(false);
		if (session != null) session.invalidate();
	}

	/** {@inheritDoc} */
	@Override
	public User currentUser(){
		return userRepository.getProfile(UserSession.getEmail(getThreadLocalRequest()));
	}

	/** {@inheritDoc} */
	@Override
	public void updateFirstAccess() throws AuthException{
		authManager.updateFirstAccess(UserSession.getEmail(getThreadLocalRequest()));
	}
}