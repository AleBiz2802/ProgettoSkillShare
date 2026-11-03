package it.unibo.profile;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;
import it.unibo.App;


public class HomeGUI {
    /** Servizio RPC usato per comunicare con il server */
    private final AuthServiceAsync authService = GWT.create(AuthService.class);
    public void mostra() {
        // Pulisce il contenuto corrente della pagina
        RootPanel.get().clear();
        HTML title = new HTML("<h1>Benvenuto: </h1>");
        Button logoutButton = new Button("Esci");
        logoutButton.setVisible(false);

        //Foto del profilo
        Image profileFoto = new Image();
        String defaultFoto = GWT.getHostPageBaseURL()+ "images/profile-picture-default.jpg";
        profileFoto.setUrl(defaultFoto);

        profileFoto.setPixelSize(80, 80);
        profileFoto.addStyleName("profile-logo");
        profileFoto.addErrorHandler(event -> {
            if (!defaultFoto.equals(profileFoto.getUrl())) {
                profileFoto.setUrl(defaultFoto);
            }
        });

        // Redirect to the modification page
        profileFoto.addClickHandler(event -> {
            App.navigate("modify-profile");
        });

        
        Label resultMessage = new Label();
        VerticalPanel mainPanel = new VerticalPanel();
        mainPanel.setSpacing(10);
        mainPanel.add(title);
        mainPanel.add(resultMessage);
        mainPanel.add(logoutButton);
        mainPanel.add(profileFoto);
        RootPanel.get().add(mainPanel);
        authService.currentUser( new AsyncCallback<Utente>() {
                    /** Metodo eseguito quando la chiamata RPC non va a buon fine
                     *
                     * @param caught  errore restituito dalla chiamata asincrona
                     */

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


                    /**
                     * Metodo eseguito quando la chiamata RPC va a buon fine
                     *
                     * @param user utente restituito dal server
                     */
                    @Override
                    public void onSuccess(Utente user) {
                        if (user == null) {
                            App.navigate("login");
                            return;
                        }
                        title.setHTML("<h1>Benvenuto: </h1>" + user.getEmail());
                        logoutButton.setVisible(true);
                         // Check whether the user has a photo
                        if (user.getFoto() != null && !user.getFoto().trim().isEmpty()) {

                            profileFoto.setUrl(GWT.getModuleBaseURL() + "upload-photo");
                    }
                }
                }
        );
        logoutButton.addClickHandler(event -> {
            authService.logout(new AsyncCallback<Void>() {

                @Override
                public void onFailure(Throwable caught) {
                    if (App.redirectIfSessionExpired(caught)) {
                        return;
                    }

                    if (caught instanceof AuthException authException) {
                        resultMessage.setText(
                                "Errore durante il logout: " + authException.getError().getMessage()
                        );
                    } else {
                        resultMessage.setText(
                                "Impossibile effettuare il logout, riprova più tardi"
                        );
                    }
                }


                @Override
                public void onSuccess(Void result) {
                    new LogInGUI().mostra();
                }
            });
        });
    }
}
