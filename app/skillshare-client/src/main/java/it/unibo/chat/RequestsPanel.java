package it.unibo.chat;

import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import it.unibo.exchange.ExchangeRequest;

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

    /**
     * Crea i riquadri.
     * @param entry l'annuncio con le richieste della coppia di utenti
     */
    RequestsPanel(AdvertRequests entry) {
        FlowPanel panel = new FlowPanel();
        panel.setStyleName("chat-requests");

        if (entry.getOpenRequest() != null) { // Sezione della Richiesta aperta
            FlowPanel open = createSection(OPEN_TITLE_TEXT);
            open.add(new RequestCard(entry.getOpenRequest(), true));
            panel.add(open);
        }
        if (!entry.getOtherRequests().isEmpty()) { // Sezione dello Storico delle richieste
            FlowPanel history = createSection(HISTORY_TITLE_TEXT);
            history.addStyleName("chat-history");
            FlowPanel list = new FlowPanel();
            list.setStyleName("chat-history-list");

            for (ExchangeRequest request : entry.getOtherRequests()) {
                list.add(new RequestCard(request, false));
            }
            history.add(list);
            panel.add(history);
        }
        initWidget(panel);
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
