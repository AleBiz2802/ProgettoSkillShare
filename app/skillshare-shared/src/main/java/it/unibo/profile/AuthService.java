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
     * @throws AuthException se l'email, lo username o la password
     * non rispettano i requisiti, oppure se email o username
     * sono già utilizzati.
     */
    Utente register(String email, String password,String username) throws AuthException;

    /**Autentica un utente registrato.
     *
     * @param email email dell'utente
     * @param password password in chiaro
     * @return profilo dell'utente autenticato
     * @throws AuthException con {@link AuthError#INVALID_CREDENTIALS}
     * se le credenziali sono mancanti o non corrette.
     */
    Utente login(String email, String password) throws AuthException;
    // Non è previsto un error per IllegalArgumentException perché sta al client verificare la presenza di entrambe le info

     /**Comunica al server che primo accesso e' stato effettuato
      * 
      * * <p>Se non è il primo accesso dell'utente, la chiamata non ha effetto. Utente viene riconosciuta dalla sessione corrente</p>
     * @throws AuthException 
      *  */
    void aggiornaPrimoAccesso() throws AuthException;

    /**Termina la sessione dell'utente autenticato.
     * <p>Se non è presente un utente autenticato, la chiamata non ha effetto.</p>
     */
    void logout();

    /**Recupera l'utente dalla sessione corrente.
     * @return <b>profilo</b> dell'utente autenticato, <br> <b>null</b> se non è presente un utente autenticato
     */
    Utente currentUser();
}