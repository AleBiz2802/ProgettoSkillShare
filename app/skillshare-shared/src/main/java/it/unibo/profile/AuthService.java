package it.unibo.profile;

import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;

@RemoteServiceRelativePath("auth")
public interface AuthService extends RemoteService {
    /**Registra un nuovo utente.
     *
     * @param email email del nuovo utente
     * @param password password in chiaro, conforme a {@link CredentialValidator#isCompliantPassword(String)}
     * @return profilo dell'utente registrato
     * @throws AuthException con {@link AuthError#EMAIL_ALREADY_USED} se l'email è già registrata
     * @throws IllegalArgumentException se email o password non rispettano il formato di {@link CredentialValidator}
     */
    Utente registra(String email, String password) throws AuthException, IllegalArgumentException;

    /**Autentica un utente registrato.
     *
     * @param email email dell'utente
     * @param password password in chiaro
     * @return profilo pubblico dell'utente autenticato
     * @throws AuthException con <br> {@link AuthError#INVALID_CREDENTIALS} <br>
     * se l'utente non esiste o la password è errata
     * @throws IllegalArgumentException se email o password sono mancanti
     */
    Utente login(String email, String password) throws AuthException, IllegalArgumentException;
    // Non è previsto un error per IllegalArgumentException perché sta al client verificare la presenza di entrambe le info

    void logout() throws AuthException;

    Utente utenteCorrente() throws AuthException;
}
