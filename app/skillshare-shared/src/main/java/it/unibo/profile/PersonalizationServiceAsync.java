package it.unibo.profile;

import com.google.gwt.user.client.rpc.AsyncCallback;

public interface PersonalizationServiceAsync {
    void aggiornaUtente(
            Utente user,
            AsyncCallback<Boolean> callback
    );

    void aggiornaDatiProfilo(
        Utente user,
        AsyncCallback<Boolean> callback
    );
    
}
