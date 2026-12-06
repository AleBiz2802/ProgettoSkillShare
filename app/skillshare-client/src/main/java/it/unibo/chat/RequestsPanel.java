package it.unibo.chat;

import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.i18n.client.DateTimeFormat;

import java.util.Date;
import java.util.List;
import java.util.function.Consumer;

import it.unibo.exchange.ExchangeRequestStatus;
import it.unibo.exchange.ExchangeRequestModification;
import it.unibo.exchange.ExchangeRequestSnapshot;
import it.unibo.exchange.ExchangeRequest;
import it.unibo.exchange.ModifyExchangeRequestGUI;
import it.unibo.exchange.Lesson;
import it.unibo.exchange.LessonDates;
import it.unibo.App;
import it.unibo.profile.User;
import it.unibo.routing.Route;

/**
 * Riquadri delle richieste di un annuncio: <i>Richiesta aperta</i> e <i>Storico delle richieste</i>.
 * <p>
 * Il primo ha il {@link RequestCard} della <i>Richiesta aperta</i>, evidenziata; il secondo ha le altre richieste,
 * nell'ordine in cui le fornisce il server. Un riquadro senza richieste non compare.
 * </p>
 */
class RequestsPanel extends Composite {
    private static final String OPEN_TITLE_TEXT = "Richiesta aperta";
    private static final String HISTORY_TITLE_TEXT = "Storico delle richieste";
    private RequestCard selectedCard;

    /**
     * Crea i riquadri.
     * @param entry             l'annuncio con le richieste della coppia di utenti
     * @param learning          true se è selezionata la scheda Imparo
     * @param user              utente autenticato
     * @param selectedRequestId ID della richiesta da evidenziare
     * @param chatParameter     contesto della chat di origine
     */
    RequestsPanel(AdvertRequests entry, boolean learning, User user, String chatParameter, String selectedRequestId, boolean operationPending, Consumer<ExchangeRequest> onAccept, Consumer<ExchangeRequest> onReject, Consumer<ExchangeRequest> onRetreat) {
        FlowPanel panel = new FlowPanel();
        panel.setStyleName("chat-requests");

        if (entry.getOpenRequest() != null) {
            FlowPanel open = createSection(OPEN_TITLE_TEXT);

            ExchangeRequest request = entry.getOpenRequest();
            RequestCard card = new RequestCard(request, true);
            selectCard(card, request, selectedRequestId);

            if (!operationPending && request.getId() != null && !request.getId().isBlank() && request.getStatus()
                    .isEditable()) {

                if (learning && user.getUsername().equals(request.getStudentUsername())) {

                    card.addAction("Modifica richiesta", () -> App.navigate(Route.MODIFY_EXCHANGE_REQUEST, ModifyExchangeRequestGUI.parameter(request.getId(), chatParameter)));

                    card.addAction("Ritira richiesta", () -> onRetreat.accept(request));
                } else if (!learning && user.getUsername().equals(request.getTeacherUsername())) {

                    if (request.getStatus() == ExchangeRequestStatus.WAITING) {
                        card.addAction("Accetta", () -> onAccept.accept(request));
                    }

                    card.addAction("Rifiuta", () -> onReject.accept(request));
                }
            }

            open.add(card);
            panel.add(open);
        }
        FlowPanel history = createSection(HISTORY_TITLE_TEXT);
        history.addStyleName("chat-history");

        FlowPanel list = new FlowPanel();
        list.setStyleName("chat-history-list");

        if (entry.getOpenRequest() != null) {
            addModifications(list, entry, entry.getOpenRequest());
        }

        for (ExchangeRequest request : entry.getOtherRequests()) {

            RequestCard card = new RequestCard(request, false);

            selectCard(card, request, selectedRequestId);

            list.add(card);
            addModifications(list, entry, request);
        }

        if (list.getWidgetCount() > 0) {
            history.add(list);
            panel.add(history);
        }
        initWidget(panel);
    }

    /** Evidenzia la scheda della richiesta selezionata. */
    private void selectCard(RequestCard card, ExchangeRequest request, String selectedRequestId) {

        if (selectedRequestId != null && selectedRequestId.equals(request.getId())) {

            card.setSelected(true);
            selectedCard = card;
        }
    }

    /** Porta in vista la richiesta selezionata. */
    void scrollToSelectedRequest() {

        if (selectedCard != null && selectedCard.isAttached()) {
            selectedCard.getElement().scrollIntoView();
        }
    }

    /** Aggiunge allo storico le modifiche della richiesta indicata. */
    private static void addModifications(FlowPanel list, AdvertRequests entry, ExchangeRequest request) {

        List<ExchangeRequestModification> modifications = entry.getModifications(request.getId());

        for (ExchangeRequestModification modification : modifications) {
            FlowPanel card = new FlowPanel();
            card.setStyleName("chat-request");

            String date = DateTimeFormat.getFormat("dd/MM/yyyy HH:mm:ss")
                    .format(new Date(modification.getModificationDate()));

            Label title = new Label("Richiesta modificata il " + date);
            title.setStyleName("chat-request-caption");

            card.add(title);
            card.add(createSnapshot("Valori precedenti", modification.getPreviousValues()));
            card.add(createSnapshot("Valori aggiornati", modification.getUpdatedValues()));

            list.add(card);
        }
    }

    /** Mostra i valori della richiesta in un determinato momento. */
    private static FlowPanel createSnapshot(String title, ExchangeRequestSnapshot snapshot) {

        FlowPanel panel = new FlowPanel();
        panel.setStyleName("chat-request-row");

        Label heading = new Label(title);
        heading.setStyleName("chat-request-caption");
        panel.add(heading);

        Lesson lesson = Lesson.parse(snapshot.getTimeSlot(), snapshot.getLessonDate());

        if (lesson != null) {
            panel.add(new Label("Lezione: " + LessonDates.toText(lesson)));
        }

        panel.add(new Label("Competenze di interesse: " + String.join(", ", snapshot.getInterestedSkills())));

        panel.add(new Label("Stato: " + snapshot.getStatus().getLabel()));

        return panel;
    }

    /** Crea un riquadro con il suo titolo. */
    private static FlowPanel createSection(String titleText) {
        FlowPanel section = new FlowPanel();
        section.setStyleName("chat-panel");
        Label title = new Label(titleText);
        title.setStyleName("chat-panel-title");
        section.add(title);
        return section;
    }
}
