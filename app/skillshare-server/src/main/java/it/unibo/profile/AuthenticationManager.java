package it.unibo.profile;

import it.unibo.database.TransactionRunner;

/**
 * Gestisce la logica di autenticazione degli utenti.
 * <p>
 * Cerca l'utente tramite l'email e confronta la password fornita con l'hash memorizzato.
 * </p>
 * @see AuthenticationInterface
 * @see PasswordHasher
 * @see AuthException
 */
public class AuthenticationManager{
	/** Repository utilizzato per accedere ai dati degli utenti. */
	private final AuthenticationInterface authRepository;
	private final TransactionRunner transactions;

	/**
	 * Costruisce un {@code AuthenticationManager} che utilizza il repository specificato.
	 * @param authRepository il repository tramite cui recuperare gli utenti: non deve essere {@code null}
	 * @param transactions   esecutore delle transazioni: non deve essere {@code null}
	 */
	AuthenticationManager(AuthenticationInterface authRepository, TransactionRunner transactions){
		this.authRepository = authRepository;
		this.transactions = transactions;
	}

	/**
	 * Autentica un utente verificandone le credenziali.
	 * <p>
	 * Il metodo esegue in ordine i seguenti controlli:
	 * </p>
	 * <ol>
	 *   <li>presenza di email e password;</li>
	 *   <li>esistenza dell'utente nel database;</li>
	 *   <li>corrispondenza tra la password fornita e l'hash memorizzato.</li>
	 * </ol>
	 * @param email    email dell'utente
	 * @param password password in chiaro fornita dall'utente
	 * @return profilo pubblico dell'utente autenticato
	 * @throws AuthException con {@link AuthError#INVALID_CREDENTIALS}
	 *                       se email o password sono mancanti, l'utente non esiste <br>
	 *                       oppure la password è errata.
	 * @implNote Utente inesistente e password errata producono lo stesso errore,
	 * per non rivelare quali email sono registrate.
	 */
	public User login(String email, String password) throws AuthException{
		if (email == null || email.isBlank() || password == null || password.isEmpty())
			throw new AuthException(AuthError.INVALID_CREDENTIALS);

		StoredUser user = authRepository.findByEmail(email);
		if (user == null || !PasswordHasher.verify(password.toCharArray(), user.getPasswordHash()))
			throw new AuthException(AuthError.INVALID_CREDENTIALS);
		return user.getProfile();
	}

	/**
	 * Aggiorna lo stato del primoAccesso.
	 * @param email email da cercare
	 */
	public void updateFirstAccess(String email) throws AuthException{
		transactions.call(() -> {
			authRepository.updateFirstAccess(email, false);
			return null;
		});
	}

}