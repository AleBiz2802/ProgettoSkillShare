package it.unibo.profile;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;
import it.unibo.App;
import it.unibo.Page;
import it.unibo.Route;
import it.unibo.form.ErrorBox;
import it.unibo.form.FieldSection;

public class LogInGUI implements Page{
    /**
     * Gestisce la schermata di log-in  dell'utente
     * <p>
     * La classe si occupa della creazione del form, e della validazione delle credenziali lato client
     * e dell'invio della richiesta di registrazione al server tramite AuthService
     * </p>
     */

    private final AuthServiceAsync authService = GWT.create(AuthService.class);

    /**
     * Decide a quale pagina va l'utente secondo lo stato del suo primo accesso
     * <p>
     * Il metodo si occupa a redirigere l'utente alla pagina della personalizzazione se e' suo primo accesso.
     * Altrimenti l'utente vede direttamente il homepage
     * </p>
     */

    private void redirectUser(Utente user){
        if (Boolean.TRUE.equals(user.getPrimoAccesso())){
            authService.aggiornaPrimoAccesso(new AsyncCallback<>(){
                @Override
                public void onSuccess(Void result){
                    user.setPrimoAccesso(false);
                    App.navigate(Route.PERSONALIZE);
                }
                @Override
                public void onFailure(Throwable caught){
                    if (App.redirectIfSessionExpired(caught))
                        return;
                    if (caught instanceof AuthException authException)
                        Window.alert(authException.getError().getMessage());
                    else Window.alert("Si è verificato un errore durante il primo accesso");
                }
            });

        }
        else App.navigate(Route.HOME);
    }

    @Override
    public void show(){
        // Pulisce il contenuto corrente della pagina
        RootPanel.get().clear();

        HTML title = new HTML("<h1>Benvenuto</h1>");
        Label subtitle = new Label("Inserisci le credenziali per accedere");
        subtitle.setStyleName("form-subtitle");
        // Campi del form
        TextBox emailField = new TextBox();
        PasswordTextBox passwordField = new PasswordTextBox();
        FieldSection emailSection = new FieldSection("Email", emailField).inline();
        FieldSection passwordSection = new FieldSection("Password", passwordField).inline();
        ErrorBox credentialsError = new ErrorBox("Email e/o password errate");
        credentialsError.setShown(false);

        FlowPanel intro = new FlowPanel();      // sottotitolo, con a destra l'errore delle credenziali
        intro.setStyleName("form-intro");
        intro.add(subtitle);
        intro.add(credentialsError);
        // Messaggio generale di esito
        Label resultMessage = new Label();
        Button loginButton = new Button("Accedi");
        loginButton.setStyleName("btn");
        loginButton.addStyleName("btn-primary");

        Anchor registrationLink = new Anchor("Non hai un account? Registrati");
        registrationLink.setStyleName("link");
        registrationLink.addClickHandler(event -> new RegistrationGui().show());

        FlowPanel actions = new FlowPanel();    // pannello inferiore delle azioni
        actions.setStyleName("form-actions");
        actions.add(registrationLink);
        actions.add(loginButton);

        // Pannello principale della schermata
        FlowPanel form = new FlowPanel();
        form.setStyleName("form");
        form.addStyleName("form-compact");
        form.add(title);
        form.add(intro);
        form.add(emailSection);
        form.add(passwordSection);
        form.add(actions);
        form.add(resultMessage);
        FlowPanel page = new FlowPanel();       // a tutta larghezza, per l'ingresso del riquadro di errore
        page.setStyleName("form-page");
        page.add(form);
        RootPanel.get().add(page);

        // Gestisce il tentativo di log in
        loginButton.addClickHandler(event -> {
            boolean valid = true;
            credentialsError.setShown(false);
            resultMessage.setText("");

            String email = emailField.getText();
            String password = passwordField.getText();

            // Vari controlli e validazioni di email e password
            if (!CredentialValidator.isValidEmail(email) || !CredentialValidator.isCompliantPassword(password)){
                credentialsError.setShown(true);
                valid = false;
            }
            // Se i dati non sono validi, interrompe la registrazione
            if (!valid) return;

            // Disabilita il bottone durante la chiamata al server
            loginButton.setEnabled(false);
            resultMessage.setText("Autenticazione in corso...");

            authService.login(email, password, new AsyncCallback<>(){
                /** Metodo eseguito quando la chiamata RPC non va a buon fine
                 * @param caught  errore restituito dalla chiamata asincrona
                 */
                @Override
                public void onFailure(Throwable caught){
                    if (App.redirectIfSessionExpired(caught)) return;
                    loginButton.setEnabled(true);

                    if (caught instanceof AuthException authException){
                        resultMessage.setText("Autenticazione fallita: " + authException.getError().getMessage());
                    } else{
                        resultMessage.setText("Autenticazione fallita: si è verificato un errore, riprova più tardi");
                    }
                }

                /**
                 * Metodo eseguito quando la chiamata RPC va a buon fine
                 * @param user utente restituito dal server
                 */
                @Override
                public void onSuccess(Utente user){
                    resultMessage.setText("Autenticazione riuscita: " + user.getEmail());
                    redirectUser(user);
                }
            });
        });
    }
}