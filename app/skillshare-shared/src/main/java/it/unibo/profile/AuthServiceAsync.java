package it.unibo.profile;

import com.google.gwt.user.client.rpc.AsyncCallback;

public interface AuthServiceAsync {

    void registra(
            String email,
            String password,
            AsyncCallback<Utente> callback
    );

    void login(
            String email,
            String password,
            AsyncCallback<Utente> callback
    );

    void logout(
            AsyncCallback<Void> callback
    );

    void utenteCorrente(
            AsyncCallback<Utente> callback
    );
}