package it.unibo.adv;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.ui.*;
import it.unibo.App;
import it.unibo.AppCallback;
import it.unibo.HasChanges;
import it.unibo.layout.Overlay;
import it.unibo.notice.ConfirmDialog;
import it.unibo.notice.ErrorMessages;
import it.unibo.notice.WarningBox;
import it.unibo.profile.User;
import it.unibo.routing.Page;
import it.unibo.routing.Route;

import java.util.ArrayList;
import java.util.List;

/**
 * Modulo per la modifica di un annuncio esistente.
 */
public class ModifyAdvGUI implements Page, HasChanges {
    private final AdvServiceAsync advService = GWT.create(AdvService.class);
    private final User user;
    private final String advertId;
    private final FlowPanel page = new FlowPanel();
    private final Label messageLabel = new Label();
    private final Overlay savingDialog = new Overlay(new Label("Attendi il completamento del salvataggio..."));
    private AdvForm advForm;
    private Button saveButton;
    private boolean saving = false;
    private int navigationId;

    public ModifyAdvGUI(User user, String advertId) {
        this.user = user;
        this.advertId = advertId;
    }

    /**
     * Descrive all'insegnante gli effetti della modifica sulle richieste dell'annuncio.
     * @param effects gli effetti della modifica, non vuoti
     * @return un avviso per ogni effetto
     */
    private static List<WarningBox> describe(AdvertUpdateEffects effects) {
        List<WarningBox> warnings = new ArrayList<>();
        if (effects.getInvalidated() > 0) {
            warnings.add(new WarningBox("Richieste che verranno invalidate: " + effects.getInvalidated()));
        }
        if (effects.getCancelled() > 0) {
            warnings.add(new WarningBox("Richieste che verranno annullate: " + effects.getCancelled()));
        }
        if (effects.getAccepted() > 0) {
            warnings.add(new WarningBox("Richieste accettate: " + effects.getAccepted() + "; le lezioni mantengono data, fascia oraria e Competenze di interesse precedentemente concordate"));
        }
        return warnings;
    }

    @Override
    public void show(AcceptsOneWidget container) {
        navigationId = App.getNavigationRequest();
        page.clear();
        page.setStyleName("form");
        page.addStyleName("form-wide");
        page.add(new HTML("<h1>Modifica annuncio</h1>"));

        messageLabel.setText("Caricamento annuncio...");
        page.add(messageLabel);
        container.setWidget(page);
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

        advService.getMyAdvert(advertId, new AppCallback<>() {

            @Override
            protected void onError(Throwable caught) {

                if (caught instanceof AdvException advException && advException.getErrors()
                        .contains(AdvError.ADVERT_NOT_AVAILABLE)) {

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
        cancelButton.addStyleName("form-actions-start");
        cancelButton.addClickHandler(event -> App.navigate(Route.MY_ADVS));

        FlowPanel actions = new FlowPanel();
        actions.setStyleName("form-actions");

        actions.add(cancelButton);
        actions.add(saveButton);

        advForm.addActions(actions);

        messageLabel.setText("");
        page.add(advForm);

        App.registerForm(this);
    }

    /**
     * Verifica la presenza di modifiche non salvate.
     */
    @Override
    public boolean hasPendingChanges() {

        return advForm != null && advForm.hasPendingChanges();
    }

    /**
     * Valida il modulo e chiede al server gli effetti della modifica sulle richieste.
     * <p> Senza effetti salva subito; altrimenti salva alla conferma dell'insegnante. </p>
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
        startSaving();
        final int requestNavigationId = navigationId;
        advService.previewUpdate(advertId, updatedAdvert, new AppCallback<>() {

            @Override
            protected void onError(Throwable caught) {
                showSaveError(caught);
            }

            @Override
            public void onSuccess(AdvertUpdateEffects effects) {
                if (!page.isAttached() || requestNavigationId != App.getNavigationRequest()) {
                    stopSaving();
                    return;
                }
                if (effects.isEmpty()) {
                    update(updatedAdvert);
                    return;
                }
                stopSaving();

                new ConfirmDialog(describe(effects), () -> {
                    if (!page.isAttached() || requestNavigationId != App.getNavigationRequest()) {
                        return;
                    }
                    startSaving();
                    update(updatedAdvert);
                }).show();
            }
        });
    }

    /** Invia le modifiche al server. */
    private void update(Advert updatedAdvert) {
        final int requestNavigationId = navigationId;
        advService.updateAdvert(advertId, updatedAdvert, new AppCallback<>() {

            @Override
            protected void onError(Throwable caught) {
                showSaveError(caught);
            }

            @Override
            public void onSuccess(Advert updated) {
                savingDialog.hide();
                if (!page.isAttached() || requestNavigationId != App.getNavigationRequest()) {
                    return;
                }
                App.unregisterForm();
                App.navigate(Route.MY_ADVS);
            }
        });
    }

    /** Blocca il modulo durante la comunicazione con il server. */
    private void startSaving() {
        saving = true;
        saveButton.setEnabled(false);
        savingDialog.showCentered();
    }

    /** Sblocca il modulo. */
    private void stopSaving() {
        savingDialog.hide();
        saving = false;
        saveButton.setEnabled(true);
    }

    /** Sblocca il modulo e mostra l'errore del salvataggio o del calcolo dei suoi effetti */
    private void showSaveError(Throwable caught) {
        stopSaving();

        if (caught instanceof it.unibo.profile.AuthException) {
            advForm.showGeneralError("Sessione scaduta. Effettua nuovamente l'accesso per salvare.");
        } else if (caught instanceof AdvException advException) {
            advForm.showErrors(advException.getErrors());
        } else {
            advForm.showGeneralError(ErrorMessages.GENERIC_ERROR);
        }
    }
}
