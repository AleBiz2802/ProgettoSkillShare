package it.unibo.profile;

import com.google.gwt.user.client.rpc.AsyncCallback;

public interface PersonalizationServiceAsync {
    void aggiorna(
            String email,
            AsyncCallback<Utente> callback
    );
    
}
