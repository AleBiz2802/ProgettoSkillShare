package it.unibo.profile;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;
import com.google.gwt.user.client.Window;

import it.unibo.App;

public class LogInGUI {
    /** Gestisce la schermata di log-in  dell'utente
     * <p>
     * La classe si occupa della creazione del form, e della validazione delle credenziali lato client
     * e dell'invio della richiesta di registrazione al server tramite AuthService
     * </p>
     */


    private final AuthServiceAsync authService = GWT.create(AuthService.class);

    /** Decide a quale pagina va l'utente secondo lo stato del suo primo accesso
     * <p>
     * Il metodo si occupa a redirigere l'utente alla pagina della personalizzazione se e' suo primo accesso. 
     * Altrimenti l'utente vede direttamente il homepage
     * </p>
     */
    
private void redirectUser(Utente user) {

    if (Boolean.TRUE.equals(user.getPrimoAccesso())) {

        authService.aggiornaPrimoAccesso(
            new AsyncCallback<Void>() {

                @Override
                public void onSuccess(Void result) {
                    user.setPrimoAccesso(false);

                    App.navigate("personalize");
                }


                @Override
                public void onFailure(Throwable caught) {
                    if (App.redirectIfSessionExpired(caught)) {
                        return;
                    }

                    if (caught instanceof AuthException authException) {
                        Window.alert(authException.getError().getMessage());
                    } else {
                        Window.alert("Si è verificato un errore durante il primo accesso");
                    }
                }

            }
        );

    } else {
        App.navigate("home");
    }
}


    public void mostra() {

        // Pulisce il contenuto corrente della pagina
        RootPanel.get().clear();

        HTML title = new HTML("<h1>Benvenuto</h1>");
        HTML subtitle = new HTML("<h3>Inserisci le credenziali per accedere</h3>");

        // Campi del form
        TextBox emailField = new TextBox();
        PasswordTextBox passwordField = new PasswordTextBox();

        // Messaggio di errore delle credenziali non trovate
        Label credentialsError = new Label();

        // Messaggio generale di esito
        Label resultMessage = new Label();
        Button loginButton = new Button("Accedi");
        Button registrationButton = new  Button("Registrati");
        registrationButton.setVisible(false);
        // Pannello principale della schermata
        VerticalPanel mainPanel = new VerticalPanel();
        mainPanel.setSpacing(10);

        mainPanel.add(title);
        mainPanel.add(subtitle);

        mainPanel.add(new Label("Email"));
        mainPanel.add(emailField);


        mainPanel.add(new Label("Password"));
        mainPanel.add(passwordField);
        mainPanel.add(credentialsError);


        mainPanel.add(resultMessage);
        mainPanel.add(loginButton);
        mainPanel.add(registrationButton);
        RootPanel.get().add(mainPanel);

        // Gestisce il tentativo di log in
        loginButton.addClickHandler(event -> {
            boolean valid = true;
            credentialsError.setText("");
            resultMessage.setText("");

            String email = emailField.getText();
            String password = passwordField.getText();

            // Vari controlli e validazioni di email e password
            if (!CredentialValidator.isValidEmail(email)||!CredentialValidator.isCompliantPassword(password)) {
                credentialsError.setText("Email e/o password errate");
                valid = false;
            }



            // Se i dati non sono validi, interrompe la registrazione
            if (!valid) {
                return;
            }

            // Disabilita il bottone durante la chiamata al server
            loginButton.setEnabled(false);
            resultMessage.setText("Autenticazione in corso...");

            authService.login(email, password, new AsyncCallback<Utente>() {
                        /** Metodo eseguito quando la chiamata RPC non va a buon fine
                         *
                         * @param caught  errore restituito dalla chiamata asincrona
                         */

                        @Override
                        public void onFailure(Throwable caught) {
                            if (App.redirectIfSessionExpired(caught)) {
                                return;
                            }

                            loginButton.setEnabled(true);

                            if (caught instanceof AuthException authException) {
                                registrationButton.setVisible(true);
                                resultMessage.setText(
                                        "Autenticazione fallita: " + authException.getError().getMessage()
                                );
                            } else {
                                resultMessage.setText(
                                        "Autenticazione fallita: si è verificato un errore, riprova più tardi"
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
                            resultMessage.setText("Autenticazione riuscita: " + user.getEmail());
                            registrationButton.setVisible(false);
                            redirectUser(user);
                        }
                    }
            );

            registrationButton.addClickHandler(e->{
                new RegistrationGui().mostra();
            });
        });
}
}