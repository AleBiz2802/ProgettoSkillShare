package it.unibo.profile;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.ui.*;

import it.unibo.App;
import it.unibo.AppCallback;
import it.unibo.routing.Page;
import it.unibo.routing.Route;
import it.unibo.form.ErrorList;
import it.unibo.form.FieldSection;
import it.unibo.form.FormErrors;
import it.unibo.notice.SuccessBox;
import it.unibo.notice.ErrorBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Gestisce la schermata registrazione dell'utente
 * <p>
 * La classe si occupa della creazione del form, e della validazione delle credenziali lato client e dell'invio della
 * richiesta di registrazione al server tramite AuthService
 * </p>
 * <p>Gli errori sono mostrati sotto il campo a cui si riferiscono.</p>
 */
public class RegistrationGui implements Page {
    private static final String GENERIC_ERROR = "Registrazione fallita: si è verificato un errore, riprova più tardi";
    private static final String PASSWORDS_MISMATCH = "Le password non coincidono";

    private final AuthServiceAsync authService = GWT.create(AuthService.class);

    private final TextBox emailField = new TextBox();
    private final TextBox usernameField = new TextBox();
    private final PasswordTextBox passwordField = new PasswordTextBox();
    private final PasswordTextBox confirmPasswordField = new PasswordTextBox();
    private final FieldSection emailSection = new FieldSection("Email", emailField).inline();
    private final FieldSection usernameSection = new FieldSection("Username", usernameField, "La username deve avere tra i 5 e 30 caratteri e può contenere '.', '_', '-'.").inline();
    private final FieldSection passwordSection = new FieldSection("Password", passwordField, "La password deve avere almeno 8 caratteri e contenere almeno un carattere speciale.").inline();
    private final FieldSection confirmPasswordSection = new FieldSection("Conferma password", confirmPasswordField).inline();
    private final ErrorList generalErrors = new ErrorList();
    private final FormErrors<AuthError> formErrors = new FormErrors<>(generalErrors, (error) -> switch (error) {
        case INVALID_EMAIL, EMAIL_ALREADY_USED -> emailSection;
        case INVALID_USERNAME, USERNAME_ALREADY_USED -> usernameSection;
        case INVALID_PASSWORD -> passwordSection;
        default -> null;
    }, AuthError::getMessage);
    /** Esito della registrazione */
    private final SuccessBox resultMessage = new SuccessBox("Registrazione in corso...");
    private final FlowPanel successMessage = new FlowPanel();
    private final Button registerButton = new Button("Registrati");

    @Override
    public void show(AcceptsOneWidget container) {
        // A ogni modifica: stato di "Registrati";
        // l'errore della conferma si toglie appena le password coincidono
        for (TextBox field : List.of(emailField, usernameField, passwordField, confirmPasswordField)) {
            field.addKeyUpHandler(event -> onInput());
            field.addValueChangeHandler(event -> onInput());
        }
        // All'uscita da un campo password: l'errore della conferma si mostra se le password non coincidono
        passwordField.addBlurHandler(event -> checkPasswordsMatch());
        confirmPasswordField.addBlurHandler(event -> checkPasswordsMatch());
        registerButton.setStyleName("btn");
        registerButton.addStyleName("btn-primary");
        registerButton.addClickHandler(event -> register());
        updateRegisterButton();

        Anchor loginLink = new Anchor("Hai già un account? Accedi");
        loginLink.setStyleName("link");
        loginLink.addClickHandler(event -> App.navigate(Route.LOGIN));

        FlowPanel actions = new FlowPanel();    // pannello inferiore delle azioni
        actions.setStyleName("form-actions");
        actions.add(loginLink);
        actions.add(registerButton);

        FlowPanel form = new FlowPanel(); // Pannello principale della schermata
        form.setStyleName("form");
        form.add(new HTML("<h1>Registrazione</h1>"));
        form.add(emailSection);
        form.add(usernameSection);
        form.add(passwordSection);
        form.add(confirmPasswordSection);
        form.add(actions);
        form.add(generalErrors);

        resultMessage.addStyleName("registration-success");
        resultMessage.getElement().setAttribute("role", "status");
        resultMessage.setVisible(false);

        form.add(resultMessage);
        form.add(successMessage);

        container.setWidget(form);
    }

    /** Gestisce il tentativo di registrazione: valida le credenziali e, se conformi, le invia al server. */
    private void register() {
        resultMessage.setVisible(false);
        successMessage.clear();
        String email = emailField.getText();
        String username = usernameField.getText();
        String password = passwordField.getText();

        List<AuthError> errors = validate(email, username, password);
        formErrors.show(errors);
        boolean passwordsMatch = passwordsMatch();
        if (!passwordsMatch) {
            formErrors.showError(confirmPasswordSection, PASSWORDS_MISMATCH);
        }
        // Se i dati non sono validi, interrompe la registrazione
        if (!errors.isEmpty() || !passwordsMatch) {
            return;
        }

        registerButton.setEnabled(false);

        resultMessage.setVisible(true);

        authService.register(email, password, username, new AppCallback<>() {
            @Override
            protected void onError(Throwable caught) {
                updateRegisterButton();
                resultMessage.setVisible(false);

                if (caught instanceof AuthException authException) {
                    formErrors.show(List.of(authException.getError()));
                } else {
                    ErrorBox error = new ErrorBox(GENERIC_ERROR);
                    error.addStyleName("registration-error");
                    successMessage.add(error);
                }
            }

            @Override
            public void onSuccess(User user) {
                resultMessage.setVisible(false);

                SuccessBox success = new SuccessBox("Registrazione riuscita: " + user.getEmail());
                success.addStyleName("registration-success");
                successMessage.add(success);
            }
        });
    }

    /**
     * Aggiorna il modulo mentre l'utente scrive: toglie l'errore della conferma se le password ora coincidono e
     * aggiorna "Registrati".
     */
    private void onInput() {
        if (passwordsMatch()) {
            confirmPasswordSection.clearErrors();
        }
        updateRegisterButton();
    }

    /** Mostra l'errore della conferma se è compilata e non coincide con la password. */
    private void checkPasswordsMatch() {
        confirmPasswordSection.clearErrors();
        if (!confirmPasswordField.getText().isEmpty() && !passwordsMatch()) {
            formErrors.showError(confirmPasswordSection, PASSWORDS_MISMATCH);
        }
    }

    /** Attiva "Registrati" solo quando tutti i campi sono compilati e le password coincidono. */
    private void updateRegisterButton() {
        registerButton.setEnabled(!emailField.getText().trim().isEmpty() && !usernameField.getText()
                .trim()
                .isEmpty() && !passwordField.getText().isEmpty() && !confirmPasswordField.getText()
                .isEmpty() && passwordsMatch());
    }

    /** @return {@code true} se la password e la sua conferma coincidono */
    private boolean passwordsMatch() {
        return CredentialValidator.passwordsMatch(passwordField.getText(), confirmPasswordField.getText());
    }

    /**
     * Controlla il formato delle credenziali con le regole condivise con il server.
     * @return gli errori riscontrati; vuota se le credenziali sono conformi
     */
    private List<AuthError> validate(String email, String username, String password) {
        List<AuthError> errors = new ArrayList<>();
        if (!CredentialValidator.isValidEmail(email)) {
            errors.add(AuthError.INVALID_EMAIL);
        }
        if (!CredentialValidator.isValidUsername(username)) {
            errors.add(AuthError.INVALID_USERNAME);
        }
        if (!CredentialValidator.isCompliantPassword(password)) {
            errors.add(AuthError.INVALID_PASSWORD);
        }
        return errors;
    }
}
