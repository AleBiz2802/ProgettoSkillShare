package it.unibo.adv;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;

import it.unibo.App;
import it.unibo.HasChanges;
import it.unibo.Page;
import it.unibo.Route;
import it.unibo.profile.User;

import java.util.List;

/**
 * Modulo per la modifica di un annuncio esistente.
 */
public class ModifyAdvGUI implements Page, HasChanges {

    private static final String GENERIC_ERROR = "Si è verificato un errore, riprova più tardi";

    static {
        StyleInjector.inject(NewAdvResources.INSTANCE.css().getText());
    }

    private final AdvServiceAsync advService = GWT.create(AdvService.class);

    private final User user;
    private final String advertId;

    private final FlowPanel page = new FlowPanel();
    private final Label messageLabel = new Label();

    private final DialogBox savingDialog = new DialogBox(false, true);

    private AdvForm advForm;
    private Button saveButton;

    private boolean saving = false;
    private int navigationId;

    public ModifyAdvGUI(User user, String advertId) {
        this.user = user;
        this.advertId = advertId;

        savingDialog.setText("Salvataggio in corso");
        savingDialog.setWidget(new Label("Attendi il completamento del salvataggio..."));
        savingDialog.setGlassEnabled(true);
    }

    @Override
    public void show() {

        navigationId = App.getNavigationRequest();

        RootPanel.get().clear();

        page.clear();
        page.setStyleName("adv-form");

        page.add(new HTML("<h1>Modifica annuncio</h1>"));

        messageLabel.setText("Caricamento annuncio...");
        page.add(messageLabel);

        RootPanel.get().add(page);

        if (advertId == null || advertId.trim().isEmpty()) {
            messageLabel.setText("Annuncio non valido.");
            return;
        }

        loadAdvert();
    }

    /**
     * Carica l'annuncio dell'utente autenticato.
     */
    private void loadAdvert() {

        final int requestNavigationId = navigationId;

        advService.getMyAdvert(advertId, new AsyncCallback<>() {

            @Override
            public void onFailure(Throwable caught) {

                if (!page.isAttached() || requestNavigationId != App.getNavigationRequest()) {
                    return;
                }

                if (App.redirectIfSessionExpired(caught)) {
                    return;
                }

                if (caught instanceof AdvException advException && advException.getErrors().contains(AdvError.ADVERT_NOT_AVAILABLE)) {

                    messageLabel.setText(AdvError.ADVERT_NOT_AVAILABLE.getMessage());
                    return;
                }

                messageLabel.setText("Impossibile caricare l'annuncio.");
            }

            @Override
            public void onSuccess(Advert advert) {

                if (!page.isAttached() || requestNavigationId != App.getNavigationRequest()) {
                    return;
                }

                if (advert == null) {
                    messageLabel.setText("Annuncio non disponibile.");
                    return;
                }

                buildForm(advert);
            }
        });
    }

    /**
     * Precompila il modulo con i dati ricevuti.
     */
    private void buildForm(Advert advert) {

        List<it.unibo.skill.Tag> profileTags = user == null ? List.of() : user.getTag();

        advForm = new AdvForm(profileTags);
        advForm.setAdvert(advert);

        saveButton = new Button("Salva modifiche");
        saveButton.setStyleName("btn");
        saveButton.addStyleName("btn-primary");
        saveButton.addClickHandler(event -> save());

        Button cancelButton = new Button("Annulla");
        cancelButton.setStyleName("btn");
        cancelButton.addStyleName("btn-danger");
        cancelButton.addClickHandler(event -> App.navigate(Route.MY_ADVS));

        FlowPanel actions = new FlowPanel();
        actions.setStyleName("form-actions");

        actions.add(cancelButton);
        actions.add(saveButton);

        advForm.addActions(actions);

        messageLabel.setText("");
        page.add(advForm);

        App.setFormListener(this);
    }

    /**
     * Verifica la presenza di modifiche non salvate.
     */
    @Override
    public boolean hasPendingChanges() {

        return advForm != null && advForm.hasPendingChanges();
    }

    /**
     * Valida il modulo e invia le modifiche al server.
     */
    private void save() {

        if (saving || advForm == null || navigationId != App.getNavigationRequest()) {
            return;
        }

        if (advForm.hasPendingTagConfirmation()) {
            advForm.showGeneralError("Attendi che la controprestazione venga confermata prima di salvare.");
            return;
        }

        Advert updatedAdvert = advForm.buildAdvert();

        List<AdvError> errors = advForm.validate(updatedAdvert);
        advForm.showErrors(errors);

        if (!errors.isEmpty()) {
            return;
        }

        saving = true;
        saveButton.setEnabled(false);
        savingDialog.center();

        final int requestNavigationId = navigationId;

        advService.updateAdvert(advertId, updatedAdvert, new AsyncCallback<>() {

            @Override
            public void onFailure(Throwable caught) {

                savingDialog.hide();

                if (!page.isAttached() || requestNavigationId != App.getNavigationRequest()) {
                    return;
                }

                saving = false;
                saveButton.setEnabled(true);

                if (App.redirectIfSessionExpired(caught)) {
                    return;
                }

                if (caught instanceof it.unibo.profile.AuthException) {
                    advForm.showGeneralError("Sessione scaduta. Effettua nuovamente l'accesso per salvare.");
                } else if (caught instanceof AdvException advException) {
                    advForm.showErrors(advException.getErrors());
                } else {
                    advForm.showGeneralError(GENERIC_ERROR);
                }
            }

            @Override
            public void onSuccess(Advert updated) {

                savingDialog.hide();

                if (!page.isAttached() || requestNavigationId != App.getNavigationRequest()) {
                    return;
                }

                App.clearFormListener();
                App.navigate(Route.MY_ADVS);
            }
        });
    }

    /**
     * Chiude la finestra di salvataggio quando si abbandona la pagina.
     */
    public void onLeave() {
        savingDialog.hide();
    }
}
