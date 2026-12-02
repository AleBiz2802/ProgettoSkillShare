package it.unibo.exchange;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import it.unibo.App;
import it.unibo.AppCallback;
import it.unibo.chat.ChatGUI;
import it.unibo.routing.Route;
import it.unibo.adv.Advert;
import it.unibo.notice.WarningBox;
import it.unibo.profile.User;
import it.unibo.profile.edit.ModifyProfileGUI;

import java.util.function.Consumer;

/**
 * Azione «Richiedi scambio» di un annuncio di un altro utente, da mostrare nei suoi dettagli.
 * <p>
 * L'azione, solo testo, apre il modulo di richiesta ({@link Route#EXCHANGE_REQUEST}) e compare solo dopo aver
 * verificato che l'utente può inviare una richiesta.
 * </p>
 * <p>
 * Se non può, al suo posto un riquadro spiega il motivo e mostra lo stato della richiesta che glielo impedisce; se la
 * richiesta è aperta, l'azione «Apri chat» porta alla chat con l'insegnante, sull'annuncio.
 * </p>
 * <p> Se nessuna competenza è compatibile propone di modificare il profilo, con il focus sul campo dei tag. </p>
 * @implNote La verifica è informativa: all'invio il server ripete i controlli.
 */
public class ExchangeRequestAction extends Composite {
    private static final ExchangeRequestServiceAsync SERVICE = GWT.create(ExchangeRequestService.class);

    static {
        StyleInjector.inject(ExchangeResources.INSTANCE.css().getText());
    }

    private final Button button = new Button("Richiedi scambio");
    private final FlowPanel notice = new FlowPanel();

    /**
     * Costruisce l'azione e verifica se l'utente può inviare la richiesta.
     * @param user   utente autenticato
     * @param advert annuncio di un altro utente
     */
    public ExchangeRequestAction(User user, Advert advert) {
        button.setStyleName("btn");
        button.setVisible(false);
        button.addClickHandler(event -> App.navigate(Route.EXCHANGE_REQUEST, advert.getId()));

        FlowPanel container = new FlowPanel();
        container.setStyleName("exchange-action");
        container.add(button);
        container.add(notice);
        initWidget(container);
        check(user, advert, () -> button.setVisible(true), notice::add, message -> notice.add(createNotice(message)));
    }

    /**
     * Verifica se l'utente può inviare una richiesta per l'annuncio.
     * <p>
     * Non può se ha già una richiesta aperta o rifiutata per l'annuncio, che chiede al server, oppure se nessuna sua
     * competenza è compresa nella controprestazione, che confronta qui.
     * </p>
     * @param user      utente autenticato
     * @param advert    annuncio di un altro utente
     * @param onAllowed eseguito se può inviarla
     * @param onDenied  riceve il riquadro che spiega perché non può
     * @param onError   riceve il messaggio se la verifica non è riuscita
     */
    static void check(User user, Advert advert, Runnable onAllowed, Consumer<WarningBox> onDenied, Consumer<String> onError) {
        final int navigationId = App.getNavigationRequest();
        SERVICE.findBlockingRequest(advert.getId(), new AppCallback<>() {
            @Override
            public void onSuccess(ExchangeRequest blockingRequest) {
                if (navigationId != App.getNavigationRequest()) {
                    return;
                }
                if (blockingRequest != null) {
                    onDenied.accept(createNotice(ExchangeRequestError.blockedBy(blockingRequest), blockingRequest));
                } else if (ExchangeRequestValidator.compatibleSkills(user.getTag(), advert.getRequestedSkills())
                        .isEmpty()) {
                    onDenied.accept(createNotice(ExchangeRequestError.NO_COMPATIBLE_SKILLS, null));
                } else { // Questo è il caso normale: l'utente può inviare la richiesta
                    onAllowed.run();
                }
            }

            @Override
            protected void onError(Throwable caught) {
                onError.accept(ExchangeFailures.message(caught));
            }
        });
    }

    /**
     * Crea il riquadro che spiega perché l'utente non può inviare la richiesta. Se la richiesta esistente è
     * modificabile, propone di modificarla.
     * @param error           il motivo
     * @param blockingRequest la richiesta che lo causa, oppure null
     */
    private static WarningBox createNotice(ExchangeRequestError error, ExchangeRequest blockingRequest) {
        FlowPanel text = new FlowPanel();
        text.add(new Label(error.getMessage()));

        if (blockingRequest != null) {
            text.add(new Label("Stato della richiesta: " + blockingRequest.getStatus().getLabel()));

            Lesson lesson = blockingRequest.getLesson();
            if (lesson != null) {
                text.add(new Label("Lezione richiesta: " + LessonDates.toText(lesson)));
            }
        }
        WarningBox warning = new WarningBox(text);
        if (error == ExchangeRequestError.OPEN_REQUEST_EXISTS) {
            warning.addAction("Apri chat", () -> App.navigate(Route.CHAT,
                    ChatGUI.parameter(blockingRequest.getTeacherUsername(), blockingRequest.getAdvertId())));
        }
        if (error == ExchangeRequestError.NO_COMPATIBLE_SKILLS) {
            warning.addAction("Modifica il profilo", () -> App.navigate(Route.MODIFY_PROFILE, ModifyProfileGUI.FOCUS_TAGS));
        }

        if (blockingRequest != null && blockingRequest.getStatus()
                .isEditable() && blockingRequest.getId() != null && !blockingRequest.getId().trim().isEmpty()) {

            warning.addAction("Modifica richiesta", () -> App.navigate(Route.MODIFY_EXCHANGE_REQUEST, blockingRequest.getId()));
        }

        return warning;
    }

    private static WarningBox createNotice(String message) {
        return new WarningBox(message);
    }
}
