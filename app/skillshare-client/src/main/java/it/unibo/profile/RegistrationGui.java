package it.unibo.profile;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.PasswordTextBox;
import com.google.gwt.user.client.ui.RootPanel;
import com.google.gwt.user.client.ui.TextBox;
import com.google.gwt.user.client.ui.VerticalPanel;
import it.unibo.App;

/**
 * Gestisce la schermata registrazione dell'utente
 * <p>
 * La classe si occupa della creazione del form, e della validazione delle credenziali lato client
 * e dell'invio della richiesta di registrazione al server tramite AuthService
 * </p>
 */
public class RegistrationGui {

    /**
     * Servizio RPC usato per comunicare con il server
     */
    private final AuthServiceAsync authService = GWT.create(AuthService.class);

    public void mostra() {

        // Pulisce il contenuto corrente della pagina
        RootPanel.get().clear();

        HTML title = new HTML("<h1>Registrazione</h1>");

        // Campi del form
        TextBox emailField = new TextBox();
        TextBox usernameField = new TextBox();
        PasswordTextBox passwordField = new PasswordTextBox();
        PasswordTextBox confirmPasswordField = new PasswordTextBox();

        // Messaggi di errore dei singoli campi
        Label emailError = new Label();
        Label usernameError = new Label();
        Label passwordError = new Label();
        Label confirmPasswordError = new Label();

        // Messaggio generale di esito
        Label resultMessage = new Label();

        // Requisiti della password mostrati all'utente
        HTML usernameRequirements = new HTML("<p>La username deve avere tra i 5 e 30 caratteri " + " e puo' contenere '.','_','-'.</p>");

        // Requisiti della password mostrati all'utente
        HTML passwordRequirements = new HTML("<p>La password deve avere almeno 8 caratteri " + "e contenere almeno un carattere speciale.</p>");

        Button registerButton = new Button("Registrati");
        Button loginButton = new Button("Hai già un account? Accedi");

        // Pannello principale della schermata
        VerticalPanel mainPanel = new VerticalPanel();
        mainPanel.setSpacing(10);

        mainPanel.add(title);

        mainPanel.add(new Label("Email"));
        mainPanel.add(emailField);
        mainPanel.add(emailError);

        mainPanel.add(new Label("Username"));
        mainPanel.add(usernameField);
        mainPanel.add(usernameRequirements);
        mainPanel.add(usernameError);

        mainPanel.add(new Label("Password"));
        mainPanel.add(passwordField);
        mainPanel.add(passwordRequirements);
        mainPanel.add(passwordError);

        mainPanel.add(new Label("Conferma password"));
        mainPanel.add(confirmPasswordField);
        mainPanel.add(confirmPasswordError);

        mainPanel.add(registerButton);
        mainPanel.add(resultMessage);
        mainPanel.add(loginButton);

        RootPanel.get().add(mainPanel);

        // Gestisce il tentativo di registrazione
        registerButton.addClickHandler(event -> {

            boolean valid = true;

            // Pulisce eventuali messaggi precedenti
            emailError.setText("");
            usernameError.setText("");
            passwordError.setText("");
            confirmPasswordError.setText("");
            resultMessage.setText("");

            String email = emailField.getText();
            String username = usernameField.getText();
            String password = passwordField.getText();
            String confirmPassword = confirmPasswordField.getText();

            // Vari controlli e validazioni di email, username e password
            if (!CredentialValidator.isValidEmail(email)) {
                emailError.setText("Email non valida");
                valid = false;
            }
            if (!CredentialValidator.isValidUsername(username)) {
                emailError.setText("Username non valida");
                valid = false;
            }

            if (!CredentialValidator.isCompliantPassword(password)) {
                passwordError.setText("La password deve avere almeno 8 caratteri e un carattere speciale");
                valid = false;
            }

            if (!CredentialValidator.passwordsMatch(password, confirmPassword)) {
                confirmPasswordError.setText("Le password non coincidono");
                valid = false;
            }

            // Se i dati non sono validi, interrompe la registrazione
            if (!valid) {
                return;
            }

            // Disabilita il bottone durante la chiamata al server
            registerButton.setEnabled(false);
            resultMessage.setText("Registrazione in corso...");

            authService.register(email, password, username, new AsyncCallback<Utente>() {
                        /** Metodo eseguito quando la chiamata RPC non va a buon fine
                         *
                         * @param caught  errore restituito dalla chiamata asincrona
                         */

                        @Override
                        public void onFailure(Throwable caught) {
                            if (App.redirectIfSessionExpired(caught)) {
                                return;
                            }

                            registerButton.setEnabled(true);

                            if (caught instanceof AuthException authException) {
                                resultMessage.setText("Registrazione fallita: " + authException.getError().getMessage());
                            } else {
                                resultMessage.setText("Registrazione fallita: si è verificato un errore, riprova più tardi");
                            }
                        }


                        /**
                         * Metodo eseguito quando la chiamata RPC va a buon fine
                         *
                         * @param user utente restituito dal server
                         */
                        @Override
                        public void onSuccess(Utente user) {
                            resultMessage.setText("Registrazione riuscita: " + user.getEmail());
                        }
                    }
            );
        });
        // Il collegamento alla schermata di login verrà aggiunto quando sarà disponibile LoginGui
        loginButton.addClickHandler(event -> {
            new LogInGUI().mostra();
        });
    }
}