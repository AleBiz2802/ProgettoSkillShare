package it.unibo.profile;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.ui.*;
import it.unibo.App;
import it.unibo.AppCallback;
import it.unibo.routing.Page;
import it.unibo.routing.Route;
import it.unibo.profile.edit.Onboarding;
import it.unibo.notice.ErrorBox;
import it.unibo.notice.ErrorMessages;
import it.unibo.notice.InlineNotice;
import it.unibo.notice.SuccessBox;
import it.unibo.notice.FloatingNotice;
import it.unibo.form.FieldSection;

/**
 * Gestisce la schermata di log-in  dell'utente
 * <p>
 * La classe si occupa della creazione del form, e della validazione delle credenziali lato client e dell'invio della
 * richiesta di registrazione al server tramite AuthService
 * </p>
 */
public class LogInGUI implements Page {
    private final AuthServiceAsync authService = GWT.create(AuthService.class);

    /**
     * Decide a quale pagina va l'utente secondo lo stato del suo primo accesso
     * <p>
     * Il metodo apre l'onboarding sopra la <i>Pagina degli annunci</i> se e' suo primo accesso. Altrimenti l'utente
     * vede direttamente la <i>Pagina degli annunci</i>
     * </p>
     */
    private void redirectUser(User user) {
        if (Boolean.TRUE.equals(user.getFirstAccess())) {
            authService.updateFirstAccess(new AppCallback<>() {
                @Override
                public void onSuccess(Void result) {
                    user.setFirstAccess(false);

                    SuccessBox success = new SuccessBox("Accesso consentito");
                    success.addStyleName("login-success");

                    new FloatingNotice(success).setAutoHide(3000).setShown(true);

                    App.navigate(Route.DEFAULT_ROUTE, Onboarding::show);
                }

                @Override
                protected void onError(Throwable caught) {
                    if (caught instanceof AuthException authException) {
                        Window.alert(authException.getError().getMessage());
                    } else {
                        Window.alert("Si è verificato un errore durante il primo accesso");
                    }
                }
            });
        } else {
            SuccessBox success = new SuccessBox("Accesso consentito");
            success.addStyleName("login-success");

            new FloatingNotice(success).setAutoHide(3000).setShown(true);

            App.navigate(Route.DEFAULT_ROUTE);
        }
    }

    @Override
    public void show(AcceptsOneWidget container) {
        HTML title = new HTML("<h1>Benvenuto</h1>");
        Label subtitle = new Label("Inserisci le credenziali per accedere");
        subtitle.setStyleName("form-subtitle");
        // Campi del form
        TextBox emailField = new TextBox();
        PasswordTextBox passwordField = new PasswordTextBox();
        FieldSection emailSection = new FieldSection("Email", emailField).inline();
        FieldSection passwordSection = new FieldSection("Password", passwordField).inline();
        InlineNotice credentialsError = new InlineNotice(new ErrorBox("Email e/o password errate"));
        credentialsError.setShown(false);
        InlineNotice genericFailure = new InlineNotice(new ErrorBox(ErrorMessages.GENERIC_ERROR)); // errore imprevisto della chiamata
        genericFailure.setShown(false);

        FlowPanel intro = new FlowPanel();      // sottotitolo, con a destra l'errore delle credenziali
        intro.setStyleName("form-intro");
        intro.add(subtitle);
        intro.add(credentialsError);
        // Messaggio generale di esito
        Label resultMessage = new Label();
        resultMessage.setStyleName("loading-box");
        resultMessage.getElement().setAttribute("role", "status");
        resultMessage.setVisible(false);
        Button loginButton = new Button("Accedi");
        loginButton.setStyleName("btn");
        loginButton.addStyleName("btn-primary");

        Anchor registrationLink = new Anchor("Non hai un account? Registrati");
        registrationLink.setStyleName("link");
        registrationLink.addClickHandler(event -> App.navigate(Route.REGISTER));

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
        form.add(genericFailure);
        container.setWidget(form);

        // Gestisce il tentativo di log in
        loginButton.addClickHandler(event -> {
            boolean valid = true;
            credentialsError.setShown(false);
            genericFailure.setShown(false);
            resultMessage.setVisible(false);

            String email = emailField.getText();
            String password = passwordField.getText();

            // Vari controlli e validazioni di email e password
            if (!CredentialValidator.isValidEmail(email) || !CredentialValidator.isCompliantPassword(password)) {
                credentialsError.setShown(true);
                valid = false;
            }
            // Se i dati non sono validi, interrompe la registrazione
            if (!valid) {
                return;
            }

            // Disabilita il bottone durante la chiamata al server
            loginButton.setEnabled(false);
            resultMessage.setText("Autenticazione in corso...");
            resultMessage.setVisible(true);

            authService.login(email, password, new AppCallback<>() {
                /** Metodo eseguito quando la chiamata RPC non va a buon fine
                 * @param caught  errore restituito dalla chiamata asincrona
                 */
                @Override
                protected void onError(Throwable caught) {
                    loginButton.setEnabled(true);
                    resultMessage.setVisible(false);

                    if (caught instanceof AuthException authException && authException.getError() == AuthError.INVALID_CREDENTIALS) {
                        credentialsError.setShown(true);
                    } else {
                        genericFailure.setShown(true);
                    }
                }

                /**
                 * Metodo eseguito quando la chiamata RPC va a buon fine
                 * @param user utente restituito dal server
                 */
                @Override
                public void onSuccess(User user) {
                    resultMessage.setVisible(false);
                    redirectUser(user);
                }
            });
        });
    }
}
