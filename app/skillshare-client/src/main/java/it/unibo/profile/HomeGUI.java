package it.unibo.profile;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;
import org.apache.juli.logging.Log;

public class HomeGUI {
    /** Servizio RPC usato per comunicare con il server */
    private final AuthServiceAsync authService = GWT.create(AuthService.class);
    public void mostra() {
        // Pulisce il contenuto corrente della pagina
        RootPanel.get().clear();
        HTML title = new HTML("<h1>Benvenuto: </h1>");
        Button logoutButton = new Button("Esci");
        logoutButton.setVisible(false);
        Label resultMessage = new Label();
        VerticalPanel mainPanel = new VerticalPanel();
        mainPanel.setSpacing(10);
        mainPanel.add(title);
        mainPanel.add(resultMessage);
        mainPanel.add(logoutButton);
        RootPanel.get().add(mainPanel);
        authService.currentUser( new AsyncCallback<Utente>() {
                    /** Metodo eseguito quando la chiamata RPC non va a buon fine
                     *
                     * @param caught  errore restituito dalla chiamata asincrona
                     */
                    @Override
                    public void onFailure(Throwable caught) {
                        // Solo AuthException porta un messaggio relativo all'utente
                        if (caught instanceof AuthException) {
                            AuthError error = ((AuthException) caught).getError();
                            resultMessage.setText("Errore: " + error.getMessage());
                        } else {
                            resultMessage.setText("SI è verificato un errore riprovare più tardi");
                        }
                    }

                    /**
                     * Metodo eseguito quando la chiamata RPC va a buon fine
                     *
                     * @param user utente restituito dal server
                     */
                    @Override
                    public void onSuccess(Utente user) {
                        title.setHTML("<h1>Benvenuto: </h1>"+user.getEmail());
                        logoutButton.setVisible(true);
                    }
                }
        );
        logoutButton.addClickHandler(event -> {
            authService.logout(new AsyncCallback<Void>() {
                @Override
                public void onFailure(Throwable caught) {

                }

                @Override
                public void onSuccess(Void result) {
                    new LogInGUI().mostra();
                }
            });
        });
    }
}
