package it.unibo.profile;

import com.google.gwt.user.client.rpc.AsyncCallback;

public interface AuthServiceAsync {
    void register(
            String email,
            String password,
            String username,
            AsyncCallback<Utente> callback
    );

    void login(
            String email,
            String password,
            AsyncCallback<Utente> callback
    );

    void aggiornaPrimoAccesso(
            AsyncCallback<Void> callback
    );
    

    void logout(
            AsyncCallback<Void> callback
    );

    void currentUser(
            AsyncCallback<Utente> callback
    );
}