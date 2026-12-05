package it.unibo.exchange;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.ui.*;

import it.unibo.App;
import it.unibo.AppCallback;
import it.unibo.HasChanges;
import it.unibo.adv.AdvService;
import it.unibo.adv.AdvServiceAsync;
import it.unibo.adv.Advert;
import it.unibo.layout.Overlay;
import it.unibo.notice.ErrorBox;
import it.unibo.notice.SuccessBox;
import it.unibo.routing.Page;
import it.unibo.routing.Route;

import java.util.List;

/**
 * Modulo per la modifica di una richiesta di scambio esistente. Consente allo studente di modificare fascia oraria,
 * data della lezione e competenze di interesse.
 */
public class ModifyExchangeRequestGUI implements Page, HasChanges {

    private static final String SAVE_TEXT = "Salva modifiche";
    private static final String SAVING_TEXT = "Salvataggio in corso...";
    private static final String EXIT_TEXT = "Torna agli annunci";
    private static final String EXIT_CHAT_TEXT = "Torna alla chat";
    private static final String PARAMETER_SEPARATOR = "/";

    static {
        StyleInjector.inject(ExchangeResources.INSTANCE.css().getText());
    }

    private final ExchangeRequestServiceAsync service = GWT.create(ExchangeRequestService.class);

    private final AdvServiceAsync advService = GWT.create(AdvService.class);

    private final String requestId;

    /** Contesto della chat di origine; null se aperto dagli annunci. */
    private final String chatParameter;

    private final FlowPanel page = new FlowPanel();

    private final Label loading = new Label("Caricamento della richiesta...");

    private final Button saveButton = new Button(SAVE_TEXT);
    private final Button cancelButton = new Button("Annulla");

    private final Overlay savingDialog = new Overlay(new Label("Attendi il completamento del salvataggio..."));

    private Advert advert;
    /** La richiesta come caricata dal server */
    private ExchangeRequest original;
    private ExchangeRequestForm form;
    private boolean saving;
    private int navigationId;

    /**
     * @param parameter ID della richiesta ed eventuale contesto della chat di origine
     */
    public ModifyExchangeRequestGUI(String parameter) {
        int separator = parameter == null ? -1 : parameter.indexOf(PARAMETER_SEPARATOR);

        requestId = separator < 0 ? parameter : parameter.substring(0, separator);

        chatParameter = separator < 0 ? null : parameter.substring(separator + 1);
    }

    /**
     * Compone il parametro della rotta di modifica a partire dall'identificativo della richiesta e dal contesto della
     * chat.
     */
    public static String parameter(String requestId, String chatParameter) {
        return chatParameter == null || chatParameter.isEmpty() ? requestId : requestId + PARAMETER_SEPARATOR + chatParameter;
    }

    @Override
    public void show(AcceptsOneWidget container) {
        navigationId = App.getNavigationRequest();

        page.clear();
        page.setStyleName("form");
        page.addStyleName("form-wide");

        page.add(new HTML("<h1>Modifica richiesta di scambio</h1>"));
        container.setWidget(page);

        if (requestId == null || requestId.trim().isEmpty()) {
            showProblem(ExchangeRequestError.REQUEST_NOT_AVAILABLE.getMessage());
            return;
        }

        page.add(loading);
        loadRequest();
    }

    /** Recupera la richiesta modificabile dello studente. */
    private void loadRequest() {
        service.getRequestForEdit(requestId, new AppCallback<>() {

            @Override
            public void onSuccess(ExchangeRequest original) {
                if (isOutdated()) {
                    return;
                }

                if (original == null) {
                    showProblem(ExchangeRequestError.REQUEST_NOT_AVAILABLE.getMessage());
                    return;
                }

                loadAdvert(original);
            }

            @Override
            protected void onError(Throwable caught) {
                showProblem(ExchangeFailures.message(caught));
            }
        });
    }

    /** Recupera le disponibilità e le competenze attuali dell'annuncio. */
    private void loadAdvert(ExchangeRequest original) {
        loading.setText("Caricamento dell'annuncio...");

        advService.getOtherUsersAdvert(original.getAdvertId(), new AppCallback<>() {

            @Override
            public void onSuccess(Advert found) {
                if (isOutdated()) {
                    return;
                }

                if (found == null) {
                    showProblem(ExchangeRequestError.ADVERT_NOT_AVAILABLE.getMessage());
                    return;
                }

                advert = found;
                showForm(original);
            }

            @Override
            protected void onError(Throwable caught) {
                showProblem(ExchangeFailures.message(caught));
            }
        });
    }

    /** Mostra il modulo con le selezioni originali ancora valide. */
    private void showForm(ExchangeRequest original) {
        this.original = original;
        page.remove(loading);
        page.add(createAdvertSummary());

        form = new ExchangeRequestForm(advert, original);

        saveButton.setStyleName("btn");
        saveButton.addStyleName("btn-primary");
        saveButton.addClickHandler(event -> save());

        cancelButton.setStyleName("btn");
        cancelButton.addStyleName("btn-danger");
        cancelButton.addStyleName("form-actions-start");

        cancelButton.addClickHandler(event -> {
            if (openedFromChat()) {
                exit();
            } else {
                App.navigateBack(Route.ADVERTS);
            }
        });

        FlowPanel actions = new FlowPanel();
        actions.setStyleName("form-actions");
        actions.add(cancelButton);
        actions.add(saveButton);

        form.addActions(actions);

        page.add(form);
        form.initializeCalendar();

        App.registerForm(this);
    }

    /** Verifica la presenza di modifiche non salvate. */
    @Override
    public boolean hasPendingChanges() {
        return saving || (form != null && form.hasPendingChanges());
    }

    @Override
    public String getLeaveMessage() {
        if (saving) {
            return "Il salvataggio è già in corso e potrebbe " + "completarsi anche lasciando la pagina. " + "Vuoi uscire comunque?";
        }

        return HasChanges.super.getLeaveMessage();
    }

    /** Chiude la finestra di salvataggio se si abbandona la pagina. */
    @Override
    public void onLeave() {
        savingDialog.hide();
    }

    /** Valida i campi modificabili e invia le modifiche al server. */
    private void save() {
        if (saving || form == null || navigationId != App.getNavigationRequest()) {
            return;
        }

        ExchangeRequest edited = new ExchangeRequest();
        edited.setAdvertId(original.getAdvertId());
        edited.setInitialMessage(original.getInitialMessage());
        edited.setTimeSlot(form.getTimeSlot());
        edited.setLessonDate(form.getLessonDate());
        edited.setInterestedSkills(form.getInterestedSkills());

        List<ExchangeRequestError> errors = ExchangeRequestValidator.validate(edited);

        form.showErrors(errors);

        if (!errors.isEmpty()) {
            return;
        }

        if (!form.isAvailabilityVerified()) {
            return;
        }

        form.showFailure(false);
        setSaving(true);

        service.updateRequest(requestId, edited, new AppCallback<>() {

            @Override
            public void onSuccess(ExchangeRequest updated) {
                if (isOutdated()) {
                    return;
                }

                setSaving(false);
                showSaved(updated);
            }

            @Override
            protected void onError(Throwable caught) {
                setSaving(false);

                if (caught instanceof ExchangeRequestException exception) {
                    form.showErrors(exception.getErrors());
                } else {
                    form.showFailure(true);
                }
            }
        });
    }

    /** Attiva o disattiva i controlli durante il salvataggio. */
    private void setSaving(boolean saving) {
        this.saving = saving;

        saveButton.setText(saving ? SAVING_TEXT : SAVE_TEXT);
        saveButton.setEnabled(!saving);
        cancelButton.setEnabled(!saving);

        form.setBusy(saving);

        if (saving) {
            savingDialog.showCentered();
        } else {
            savingDialog.hide();
        }
    }

    /** Mostra l'esito della modifica confermata. */
    private void showSaved(ExchangeRequest updated) {
        App.unregisterForm();
        form = null;

        page.clear();
        page.add(new HTML("<h1>Modifica richiesta di scambio</h1>"));

        FlowPanel summary = new FlowPanel();
        summary.setStyleName("exchange-sent-summary");

        Label title = new Label("Richiesta modificata");
        title.setStyleName("exchange-sent-title");

        summary.add(title);

        summary.add(new Label("Annuncio: " + advert.getTitle() + ", di " + advert.getAuthor()));

        summary.add(new Label("Lezione richiesta: " + LessonDates.toText(updated.getLesson())));

        summary.add(new Label("Stato: in attesa della risposta dell'insegnante"));

        page.add(new SuccessBox(summary));

        FlowPanel actions = new FlowPanel();
        actions.setStyleName("form-actions");
        actions.add(createExitButton());

        page.add(actions);
    }

    /** Mostra un problema che impedisce l'apertura del modulo. */
    private void showProblem(String message) {
        page.remove(loading);

        ErrorBox problem = new ErrorBox(message);

        problem.addAction(openedFromChat() ? EXIT_CHAT_TEXT : EXIT_TEXT, this::exit);

        page.add(problem);
    }

    /** Mostra il titolo e l'autore dell'annuncio. */
    private FlowPanel createAdvertSummary() {
        FlowPanel summary = new FlowPanel();
        summary.setStyleName("exchange-advert");

        Label title = new Label(advert.getTitle());
        title.setStyleName("exchange-advert-title");

        Label author = new Label("Annuncio di " + advert.getAuthor());
        author.setStyleName("exchange-advert-author");

        summary.add(title);
        summary.add(author);

        return summary;
    }

    /** Pulsante per tornare alla chat di origine o agli annunci. */
    private Button createExitButton() {
        Button exit = new Button(openedFromChat() ? EXIT_CHAT_TEXT : EXIT_TEXT);

        exit.setStyleName("btn");
        exit.addStyleName("btn-primary");

        exit.addClickHandler(event -> exit());

        return exit;
    }

    /** Indica se il modulo è stato aperto dalla chat. */
    private boolean openedFromChat() {
        return chatParameter != null && !chatParameter.isEmpty();
    }

    /** Torna alla chat di origine oppure agli annunci. */
    private void exit() {
        if (openedFromChat()) {
            App.navigate(Route.CHAT, chatParameter);
        } else {
            App.navigate(Route.ADVERTS);
        }
    }
}