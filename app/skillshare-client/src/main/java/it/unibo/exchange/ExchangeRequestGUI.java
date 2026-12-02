package it.unibo.exchange;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.ui.*;
import it.unibo.App;
import it.unibo.AppCallback;
import it.unibo.HasChanges;
import it.unibo.chat.ChatGUI;
import it.unibo.routing.Page;
import it.unibo.routing.Route;
import it.unibo.adv.AdvService;
import it.unibo.adv.AdvServiceAsync;
import it.unibo.adv.Advert;
import it.unibo.form.FieldSection;
import it.unibo.notice.ErrorBox;
import it.unibo.notice.SuccessBox;
import it.unibo.notice.WarningBox;
import it.unibo.profile.User;
import it.unibo.skill.Tag;
import it.unibo.skill.TagChips;

import java.util.ArrayList;
import java.util.List;

/**
 * Modulo con cui uno studente invia una richiesta di scambio all'autore di un annuncio.
 * <p>
 * Lo studente sceglie fascia oraria e data della lezione, le competenze di interesse e scrive il messaggio per
 * l'insegnante; i campi sono quelli di {@link ExchangeRequestForm}.
 * </p>
 * @implNote La pagina si apre sull'ID dell'annuncio ({@link Route#EXCHANGE_REQUEST}): all'apertura legge i dati
 * aggiornati dell'annuncio e verifica con {@link ExchangeRequestAction#check} se l'utente può inviare la richiesta. Con
 * una richiesta già aperta o rifiutata, o senza competenze compatibili, mostra il motivo al posto del modulo; vale
 * anche tornando indietro dopo un invio.
 * <br> Dopo l'invio, «Apri chat» porta alla chat con l'insegnante, nella scheda <i>Imparo</i> sull'annuncio.
 */
public class ExchangeRequestGUI implements Page, HasChanges {
    private static final String SEND_TEXT = "Invia richiesta";
    private static final String SENDING_TEXT = "Invio in corso...";
    private static final String EXIT_TEXT = "Torna agli annunci";
    private static final String TO_TEACHER_MESSAGE_HINT = "Presentati e spiega cosa vorresti imparare: apre la conversazione con l'insegnante.";

    static {
        StyleInjector.inject(ExchangeResources.INSTANCE.css().getText());
    }

    private final ExchangeRequestServiceAsync service = GWT.create(ExchangeRequestService.class);
    private final AdvServiceAsync advService = GWT.create(AdvService.class);
    private List<Tag> offeredSkills;
    private final User user;
    private final String advertId;
    private final Label loading = new Label("Caricamento dell'annuncio...");
    private final TextArea messageBox = new TextArea();
    private final Button sendButton = new Button(SEND_TEXT);
    private final Button cancelButton = new Button("Annulla");
    private final FlowPanel page = new FlowPanel();
    private Advert advert;
    private ExchangeRequestForm form;
    private boolean sending;
    private int navigationId;

    /**
     * Costruisce il modulo per un annuncio.
     * @param user     utente autenticato, che invia la richiesta
     * @param advertId identificativo dell'annuncio di un altro utente a cui si riferisce la richiesta;
     */
    public ExchangeRequestGUI(User user, String advertId) {
        this.user = user;
        this.advertId = advertId;
    }

    /** @return {@code true} se l'utente ha scelto o scritto qualcosa e la richiesta non è stata inviata */
    @Override
    public boolean hasPendingChanges() {
        return form != null && (form.hasPendingChanges() || !messageBox.getText().trim().isEmpty());
    }

    @Override
    public void show(AcceptsOneWidget container) {
        navigationId = App.getNavigationRequest();
        page.clear();

        page.setStyleName("form");
        page.addStyleName("form-wide");
        page.add(new HTML("<h1>Richiesta di scambio</h1>"));
        container.setWidget(page);

        if (advertId == null) {
            showProblem(ExchangeRequestError.ADVERT_NOT_AVAILABLE.getMessage());
            return;
        }
        page.add(loading);
        final int requestNavigationId = navigationId;
        advService.getOtherUsersAdvert(advertId, new AppCallback<>() {
            @Override
            public void onSuccess(Advert found) {
                if (requestNavigationId != App.getNavigationRequest()) {
                    return;
                }
                advert = found;
                ExchangeRequestAction.check(user, advert, ExchangeRequestGUI.this::showForm, ExchangeRequestGUI.this::showDenied, ExchangeRequestGUI.this::showProblem);
            }   // La chiamata a check() può mostrare il modulo o il motivo per cui non si può inviare la richiesta

            @Override
            protected void onError(Throwable caught) {
                showProblem(ExchangeFailures.message(caught));
            }
        });
    }

    /** Mostra il modulo per l'annuncio. */
    private void showForm() {
        page.remove(loading);
        page.add(createAdvertSummary());

        offeredSkills = ExchangeRequestValidator.compatibleSkills(user.getTag(), advert.getRequestedSkills());

        form = new ExchangeRequestForm(advert, advert.getTaughtSkills());

        TagChips offeredChips = new TagChips(offeredSkills);

        FieldSection offeredField = new FieldSection("Competenze offerte", offeredChips, "Sono le tue competenze comprese nella controprestazione di questo annuncio");

        form.addField(offeredField, ExchangeRequestError.NO_COMPATIBLE_SKILLS);

        if (!canSend()) {
            form.showErrors(List.of(ExchangeRequestError.NO_COMPATIBLE_SKILLS));
        }

        messageBox.setVisibleLines(5);

        FieldSection messageField = new FieldSection("Messaggio per l'insegnante", messageBox, TO_TEACHER_MESSAGE_HINT);

        messageBox.addKeyUpHandler(event -> messageField.clearErrors());
        form.addField(messageField, ExchangeRequestError.MESSAGE_MISSING);

        sendButton.setStyleName("btn");
        sendButton.setEnabled(canSend());
        sendButton.addClickHandler(event -> send());

        cancelButton.setStyleName("btn");
        cancelButton.addStyleName("btn-danger");
        cancelButton.addStyleName("form-actions-start");
        cancelButton.addClickHandler(event -> App.navigateBack(Route.ADVERTS));

        FlowPanel actions = new FlowPanel();
        actions.setStyleName("form-actions");
        actions.add(cancelButton);
        actions.add(sendButton);

        form.addActions(actions);

        page.add(form);
        App.registerForm(this);
    }

    /** Verifica la compatibilità con la controprestazione. */
    private boolean canSend() {
        return !offeredSkills.isEmpty();
    }

    /** Costruisce la richiesta da inviare al server. */
    private ExchangeRequest buildRequest() {
        ExchangeRequest request = new ExchangeRequest();

        request.setAdvertId(advert.getId());
        request.setTimeSlot(form.getTimeSlot());
        request.setLessonDate(form.getLessonDate());
        request.setInterestedSkills(form.getInterestedSkills());
        request.setInitialMessage(messageBox.getText());

        return request;
    }

    /** Valida una nuova richiesta di scambio. */
    private List<ExchangeRequestError> validate(ExchangeRequest request) {
        List<ExchangeRequestError> errors = new ArrayList<>(ExchangeRequestValidator.validate(request));

        if (!canSend()) {
            errors.add(ExchangeRequestError.NO_COMPATIBLE_SKILLS);
        }

        return errors;
    }

    /** Mostra perché l'utente non può inviare la richiesta, al posto del modulo. */
    private void showDenied(WarningBox notice) {
        page.remove(loading);
        page.add(createAdvertSummary()); // Mostra il contesto dell'annuncio, anche se non può inviare la richiesta
        page.add(notice);
        FlowPanel actions = new FlowPanel();
        actions.setStyleName("form-actions");
        actions.add(createExitButton());
        page.add(actions);
    }

    /** Mostra un problema che impedisce di aprire il modulo, con il collegamento per tornare agli annunci. */
    private void showProblem(String message) {
        page.remove(loading);
        ErrorBox problem = new ErrorBox(message);
        problem.addAction(EXIT_TEXT, () -> App.navigate(Route.ADVERTS));
        page.add(problem);
    }

    /** Riquadro con titolo e autore dell'annuncio */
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

    /** Pulsante che lascia la pagina per tornare agli annunci */
    private Button createExitButton() {
        Button exit = new Button(EXIT_TEXT);
        exit.setStyleName("btn");
        exit.addStyleName("btn-primary");
        exit.addClickHandler(event -> App.navigate(Route.ADVERTS));
        return exit;
    }

    /** Valida il modulo e invia la richiesta, una sola alla volta. */
    private void send() {
        if (sending || form == null || navigationId != App.getNavigationRequest()) {
            return;
        }
        ExchangeRequest request = buildRequest();
        List<ExchangeRequestError> errors = validate(request);
        form.showErrors(errors);
        if (!errors.isEmpty()) {
            return;
        }
        if (!form.isAvailabilityVerified()) {
            return;
        }

        form.showFailure(false);
        setSending(true);
        final int requestNavigationId = navigationId;
        service.sendRequest(request, new AppCallback<>() {
            @Override
            public void onSuccess(ExchangeRequest sent) {
                if (requestNavigationId != App.getNavigationRequest()) {
                    return;
                }
                showSent(sent);
            }

            @Override
            protected void onError(Throwable caught) {
                setSending(false);
                if (caught instanceof ExchangeRequestException exception) {
                    form.showErrors(exception.getErrors());
                } else {
                    form.showFailure(true);
                }
            }
        });
    }

    /** Attiva o disattiva i controlli durante l'invio. */
    private void setSending(boolean sending) {
        this.sending = sending;
        sendButton.setText(sending ? SENDING_TEXT : SEND_TEXT);
        sendButton.setEnabled(!sending && canSend());
        cancelButton.setEnabled(!sending);
        form.setBusy(sending);
    }

    /** Sostituisce il modulo con l'esito dell'invio. */
    private void showSent(ExchangeRequest sent) {
        App.unregisterForm();
        form = null;
        page.clear();
        page.add(new HTML("<h1>Richiesta di scambio</h1>"));

        FlowPanel summary = new FlowPanel();
        summary.setStyleName("exchange-sent-summary");
        Label title = new Label("Richiesta inviata");
        title.setStyleName("exchange-sent-title");
        summary.add(title);
        summary.add(new Label("Annuncio: " + advert.getTitle() + ", di " + advert.getAuthor()));
        summary.add(new Label("Lezione richiesta: " + LessonDates.toText(sent.getLesson())));
        summary.add(new Label("Stato: in attesa della risposta dell'insegnante"));
        SuccessBox success = new SuccessBox(summary);
        success.addAction("Apri chat", () -> App.navigate(Route.CHAT, ChatGUI.parameter(advert.getAuthor(), advert.getId())));
        page.add(success);

        FlowPanel actions = new FlowPanel();
        actions.setStyleName("form-actions");
        actions.add(createExitButton());
        page.add(actions);
    }
}
