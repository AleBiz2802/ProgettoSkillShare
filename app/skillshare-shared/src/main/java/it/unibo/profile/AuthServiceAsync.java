package it.unibo.profile;

import com.google.gwt.user.client.rpc.AsyncCallback;

public interface AuthServiceAsync {
    void register(
            String email,
            String password,
            String username,
            AsyncCallback<User> callback
    );

    void login(
            String email,
            String password,
            AsyncCallback<User> callback
    );

    void updateFirstAccess(
            AsyncCallback<Void> callback
    );
    

    void logout(
            AsyncCallback<Void> callback
    );

    void currentUser(
            AsyncCallback<User> callback
    );
}