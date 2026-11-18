package it.unibo.profile;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;

import it.unibo.Page;
import it.unibo.Route;



/**
 * Gestisce la schermata di aggiungere i campi personalizzati
 * <p>
 * La classe si occupa della creazione del form, dell'aggiornamento dei campi al lato client
 * e dell'invio della richiesta di aggiornamento al server tramite PersonalizationService
 * </p>
 *
 * @implNote Foto viene spedito al server con {@code PhotoUploadServlet} mentre la bio e le competenze attraverso il {@link PersonalizationService}.
 * This decision is made because the service cannot transfer a file to the server
 */
public class PersonalizeGUI implements Page {

    @Override
    public void show() {
        RootPanel.get().clear();

        Label resultMessage = new Label();

        //Pannello principale della pagina
        VerticalPanel mainPanel = new VerticalPanel();
        mainPanel.setSpacing(10);
        mainPanel.add(resultMessage);
        RootPanel.get().add(mainPanel);

        

        AuthServiceAsync authService = GWT.create(AuthService.class);
        authService.currentUser(new AsyncCallback<Utente>() {

            @Override
            public void onSuccess(Utente user) {
                ProfileForm profileForm = new ProfileForm(user,
                "Personalizza il profilo",
                "Aggiungi una biografia, una foto e i tuoi tag",
                "Salta",
                Route.HOME
                );
                mainPanel.clear();
                mainPanel.add(profileForm);
            }

            @Override
            public void onFailure(Throwable caught) {
                resultMessage.setText("Il form non si e' riuscito a caricarsi");
            }
        });


      
    }
}


