package it.unibo.profile;

import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;

@RemoteServiceRelativePath("auth")
public interface AuthService extends RemoteService {

    Utente registra(String email, String password) throws AuthException;

    Utente login(String email, String password) throws AuthException;

    void logout() throws AuthException;

    Utente utenteCorrente() throws AuthException;

}