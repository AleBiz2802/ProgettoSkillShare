package it.unibo.chat;

import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.Button;

import java.util.function.Consumer;

import it.unibo.exchange.ExchangeRequestStatus;
import it.unibo.exchange.ExchangeRequest;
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
     * @param selectedRequestId ID della richiesta da evidenziare, di cui si mostrano gli aggiornamenti
     * @param onSelect          riceve la richiesta quando l'utente ne seleziona un'altra
     */
    RequestsPanel(AdvertRequests entry, boolean learning, User user, String selectedRequestId, Consumer<ExchangeRequest> onSelect, boolean operationPending, Consumer<ExchangeRequest> onAccept, Consumer<ExchangeRequest> onReject, Consumer<ExchangeRequest> onRetreat) {
        FlowPanel panel = new FlowPanel();
        panel.setStyleName("chat-requests");

        if (entry.getOpenRequest() != null) {
            FlowPanel open = createSection(OPEN_TITLE_TEXT);

            ExchangeRequest request = entry.getOpenRequest();
            RequestCard card = new RequestCard(request, true);
            card.setOnSelect(() -> select(card, request, onSelect));
            selectCard(card, request, selectedRequestId);

            if (!operationPending && request.getId() != null && !request.getId().isBlank() && request.getStatus()
                    .isEditable()) {
                if (learning && user.getUsername().equals(request.getStudentUsername())) {
                    card.addAction("Modifica richiesta", () -> App.navigate(Route.MODIFY_EXCHANGE_REQUEST, request.getId()));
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
        FlowPanel history = new FlowPanel();
        history.setStyleName("chat-panel");
        history.addStyleName("chat-history");

        Button historyToggle = new Button();
        historyToggle.setStyleName("chat-history-toggle");

        history.add(historyToggle);

        FlowPanel list = new FlowPanel();
        list.setStyleName("chat-history-list");

        for (ExchangeRequest request : entry.getOtherRequests()) {
            RequestCard card = new RequestCard(request, false);
            card.setOnSelect(() -> select(card, request, onSelect));

            selectCard(card, request, selectedRequestId);
            list.add(card);
        }
        if (list.getWidgetCount() > 0) {
            history.add(list);

            boolean initiallyExpanded = selectedCard != null && selectedCard.getParent() == list;

            setHistoryExpanded(history, list, historyToggle, initiallyExpanded);

            historyToggle.addClickHandler(event -> setHistoryExpanded(history, list, historyToggle, !list.isVisible()));

            panel.add(history);
        }
        initWidget(panel);
    }

    private void setHistoryExpanded(FlowPanel history, FlowPanel list, Button toggle, boolean expanded) {

        list.setVisible(expanded);

        history.setStyleName("chat-history-expanded", expanded);

        toggle.setText(HISTORY_TITLE_TEXT + " (" + list.getWidgetCount() + ")");

        toggle.getElement().setAttribute("aria-expanded", String.valueOf(expanded));
    }

    /** Evidenzia la scheda della richiesta selezionata. */
    private void selectCard(RequestCard card, ExchangeRequest request, String selectedRequestId) {
        if (selectedRequestId != null && selectedRequestId.equals(request.getId())) {
            card.setSelected(true);
            selectedCard = card;
        }
    }

    /** Seleziona la scheda scelta dall'utente: la evidenzia e comunica la sua richiesta. */
    private void select(RequestCard card, ExchangeRequest request, Consumer<ExchangeRequest> onSelect) {
        if (card == selectedCard) {
            return;
        }
        clearSelection();
        card.setSelected(true);
        selectedCard = card;
        onSelect.accept(request);
    }

    /** Toglie l'evidenza alla scheda selezionata, se c'è. */
    void clearSelection() {
        if (selectedCard != null) {
            selectedCard.setSelected(false);
            selectedCard = null;
        }
    }

    /** Porta in vista la richiesta selezionata. */
    void scrollToSelectedRequest() {
        if (selectedCard != null && selectedCard.isAttached()) {
            selectedCard.getElement().scrollIntoView();
        }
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
