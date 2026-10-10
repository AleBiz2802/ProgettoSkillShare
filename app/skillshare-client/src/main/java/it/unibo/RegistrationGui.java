package it.unibo;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.PasswordTextBox;
import com.google.gwt.user.client.ui.RootPanel;
import com.google.gwt.user.client.ui.TextBox;
import com.google.gwt.user.client.ui.VerticalPanel;

/**
 * Gestisce la schermata registrazione dell'utente
 *
 * La classe si occupa della creazione del form, e della validazione
 * delle credenziali lato client e dell'invio della richiesta
 * di registrazione al server tramite AuthService
 */
public class RegistrationGui {

    /** Servizio RPC usato per comunicare con il server */
    private final AuthServiceAsync authService = GWT.create(AuthService.class);

    public void mostra() {

        /** Pulisce il contenuto corrente della pagina */
        RootPanel.get().clear();

        HTML title = new HTML("<h1>Registrazione</h1>");

        /** Campi del form */
        TextBox emailField = new TextBox();
        PasswordTextBox passwordField = new PasswordTextBox();
        PasswordTextBox confirmPasswordField = new PasswordTextBox();

        /** Messaggi di errore dei singoli campi */
        Label emailError = new Label();
        Label passwordError = new Label();
        Label confirmPasswordError = new Label();

        /** Messaggio generale di esito */
        Label resultMessage = new Label();

        /** Requisiti della password mostrati all'utente */
        HTML passwordRequirements = new HTML("<p>La password deve avere almeno 8 caratteri " + "e contenere almeno un carattere speciale.</p>");

        Button registerButton = new Button("Registrati");
        Button loginButton = new Button("Hai già un account? Accedi");

        /** Pannello principale della schermata */
        VerticalPanel mainPanel = new VerticalPanel();
        mainPanel.setSpacing(10);

        mainPanel.add(title);

        mainPanel.add(new Label("Email"));
        mainPanel.add(emailField);
        mainPanel.add(emailError);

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

        /** Gestisce il tentativo di registrazione */
        registerButton.addClickHandler(event -> {

            boolean valid = true;

            /** Pulisce eventuali messaggi precedenti */
            emailError.setText("");
            passwordError.setText("");
            confirmPasswordError.setText("");
            resultMessage.setText("");

            String email = emailField.getText();
            String password = passwordField.getText();
            String confirmPassword = confirmPasswordField.getText();

            /** Vari controlli e validazioni di email e password*/
            if (!CredentialValidator.isValidEmail(email)) {
                emailError.setText("Email non valida");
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

            /** Se i dati non sono validi, interrompe la registrazione */
            if (!valid) {
                return;
            }

            /** Disabilita il bottone durante la chiamata al server */
            registerButton.setEnabled(false);
            resultMessage.setText("Registrazione in corso...");

            authService.registra(email, password, new AsyncCallback<Utente>() {

                        /**
                         *  Metodo eseguito quando la chiamata RPC non va a buon fine
                         *
                         * @param caught  errore restituito dalla chiamata asincrona
                         */
                        @Override
                        public void onFailure(Throwable caught) {
                            registerButton.setEnabled(true);

                            // Solo AuthException porta un messaggio relativo all'utente
                            if (caught instanceof AuthException) {
                                AuthError error = ((AuthException) caught).getError();
                                resultMessage.setText("Registrazione fallita: " + error.getMessage());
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

        /** Il collegamento alla schermata di login verrà aggiunto quando sarà disponibile LoginGui */
        loginButton.addClickHandler(event -> {
            resultMessage.setText("Schermata di login non ancora disponibile");
        });
    }
}