
package it.unibo.profile;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;

import it.unibo.App;
import it.unibo.Page;
import it.unibo.Route;

public class HomeGUI implements Page {

    /** Servizio RPC usato per comunicare con il server */
    private final AuthServiceAsync authService = GWT.create(AuthService.class);

    @Override
    public void show() {

        RootPanel.get().clear();

        HTML title = new HTML("<h1>Benvenuto: </h1>");

        Button logoutButton = new Button("Esci");
        logoutButton.setVisible(false);

        Button myAdvsButton = new Button("I miei annunci");
        myAdvsButton.setStyleName("btn");
        myAdvsButton.addStyleName("btn-primary");
        myAdvsButton.setVisible(false);

        myAdvsButton.addClickHandler(
                event -> App.navigate(Route.MY_ADVS)
        );

        ProfilePhoto profileFoto = new ProfilePhoto();
        profileFoto.addStyleName("profile-logo");
        profileFoto.addClickHandler(
                event -> App.navigate(Route.VIEW_PROFILE)
        );

        Label resultMessage = new Label();

        VerticalPanel mainPanel = new VerticalPanel();
        mainPanel.setSpacing(10);

        mainPanel.add(title);
        mainPanel.add(resultMessage);
        mainPanel.add(logoutButton);
        mainPanel.add(profileFoto);
        mainPanel.add(myAdvsButton);

        RootPanel.get().add(mainPanel);

        authService.currentUser(new AsyncCallback<>() {

            @Override
            public void onFailure(Throwable caught) {

                if (App.redirectIfSessionExpired(caught)) {
                    return;
                }

                if (caught instanceof AuthException authException) {
                    resultMessage.setText(
                            "Errore: " + authException.getError().getMessage()
                    );
                } else {
                    resultMessage.setText(
                            "Si è verificato un errore, riprova più tardi"
                    );
                }
            }

            @Override
            public void onSuccess(Utente user) {

                if (user == null) {
                    App.navigate(Route.LOGIN);
                    return;
                }

                title.setHTML("<h1>Benvenuto: </h1>" + user.getEmail());

                logoutButton.setVisible(true);
                myAdvsButton.setVisible(true);

                profileFoto.show(user);
            }
        });

        logoutButton.addClickHandler(event -> {

            authService.logout(new AsyncCallback<Void>() {

                @Override
                public void onFailure(Throwable caught) {

                    if (App.redirectIfSessionExpired(caught)) {
                        return;
                    }

                    if (caught instanceof AuthException authException) {
                        resultMessage.setText(
                                "Errore durante il logout: "
                                        + authException.getError().getMessage()
                        );
                    } else {
                        resultMessage.setText(
                                "Impossibile effettuare il logout, riprova più tardi"
                        );
                    }
                }

                @Override
                public void onSuccess(Void result) {
                    App.navigate(Route.LOGIN);
                }
            });
        });
    }
}
