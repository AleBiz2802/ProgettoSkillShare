package it.unibo.profile;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;

import it.unibo.Page;
import it.unibo.Route;


/**
 * Gestisce la schermata di modifica del profilo.
 * <p>
 * La classe si occupa della creazione del form, dell'aggiornamento
 * dei campi lato client e dell'invio delle modifiche al server.
 * </p>
 * @implNote La foto viene inviata tramite PhotoUploadServlet,
 * mentre la biografia e le competenze vengono aggiornate
 * attraverso il servizio di personalizzazione.
 */
public class ModifyProfileGUI implements Page{

    private final AuthServiceAsync authService = GWT.create(AuthService.class);

    @Override
    public void show(){

        RootPanel.get().clear();
        Label resultMessage = new Label();

        // Pannello principale della pagina
        VerticalPanel mainPanel = new VerticalPanel();
        mainPanel.setSpacing(10);
        mainPanel.add(resultMessage);
        RootPanel.get().add(mainPanel);

        authService.currentUser(new AsyncCallback<Utente>(){

            @Override
            public void onSuccess(Utente user){

                ProfileForm profileForm = new ProfileForm(
                    user,
                    "Modifica profilo",
                    "Aggiorna le informazioni del tuo profilo",
                    "Esci",
                    Route.HOME
                );
                mainPanel.add(profileForm);
            }

            @Override
            public void onFailure(Throwable caught){

                resultMessage.setText("Errore nel caricamento del profilo, riprova piu' tardi");
            }
        });   
    }
}
