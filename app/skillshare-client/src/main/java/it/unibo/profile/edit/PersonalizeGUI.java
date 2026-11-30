package it.unibo.profile.edit;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.AcceptsOneWidget;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import it.unibo.App;
import it.unibo.Page;
import it.unibo.Route;
import it.unibo.profile.AuthService;
import it.unibo.profile.AuthServiceAsync;
import it.unibo.profile.User;

/**
 * Gestisce la pagina di personalizzazione iniziale del profilo
 * <p>
 * Recupera l'utente autenticato e visualizza il ProfileForm. <br> La gestione dei campi e il salvataggio sono
 * delegati a {@link ProfileForm}.
 * </p>
 */
public class PersonalizeGUI implements Page {

    @Override
    public void show(AcceptsOneWidget container) {
        Label resultMessage = new Label();

        //Pannello principale della pagina
        FlowPanel mainPanel = new FlowPanel();
        mainPanel.add(resultMessage);
        container.setWidget(mainPanel);

        AuthServiceAsync authService = GWT.create(AuthService.class);
        authService.currentUser(new AsyncCallback<>() {

            @Override
            public void onSuccess(User user) {
                ProfileForm profileForm = new ProfileForm(
                        user,
                        "Personalizza il profilo",
                        "Aggiungi una biografia, una foto e i tuoi tag",
                        "Salta",
                        () -> App.navigate(Route.HOME),
                        () -> App.navigate(Route.VIEW_PROFILE)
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
