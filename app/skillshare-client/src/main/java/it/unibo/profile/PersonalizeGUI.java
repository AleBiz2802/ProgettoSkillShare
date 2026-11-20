package it.unibo.profile;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.RootPanel;
import com.google.gwt.user.client.ui.VerticalPanel;
import it.unibo.Page;
import it.unibo.Route;

/**
 * Gestisce la pagina di personalizzazione iniziale del profilo
 * <p>
 * * Recupera l'utente autenticato e visualizza il ProfileForm.
 * La gestione dei campi e il salvataggio sono delegati a {@link ProfileForm}.
 * </p>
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
                Route.HOME,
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


