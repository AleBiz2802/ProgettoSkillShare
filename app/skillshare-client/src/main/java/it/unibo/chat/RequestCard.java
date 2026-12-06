package it.unibo.chat;

import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.Widget;
import it.unibo.control.ActionLink;
import it.unibo.exchange.ExchangeRequest;
import it.unibo.exchange.ExchangeRequestStatus;
import it.unibo.exchange.Lesson;
import it.unibo.exchange.LessonDates;
import it.unibo.skill.Tag;
import it.unibo.skill.TagChips;

import java.util.List;

/**
 * Scheda di una richiesta di scambio, nei riquadri <i>Richiesta aperta</i> e <i>Storico delle richieste</i>.
 * <p>
 * Mostra fascia oraria e data della lezione ({@link LessonDates}), le competenze di interesse e quelle offerte; lo
 * stato ({@link ExchangeRequestStatus#getLabel()}) è in un badge in alto a destra, del colore dello stato.
 * </p>
 * <p>La <i>Richiesta aperta</i> è evidenziata; le azioni si aggiungono con {@link #addAction(String, Runnable)}.</p>
 */
class RequestCard extends Composite {
    private static final String STATUS_STYLE_PREFIX = "request-status-";
    private static final String NONE_TEXT = "Nessuna";

    private final FlowPanel card = new FlowPanel();
    private FlowPanel actions;

    /**
     * Crea la scheda.
     * @param request la richiesta da mostrare
     * @param open    {@code true} se è la <i>Richiesta aperta</i>: viene evidenziata
     */
    RequestCard(ExchangeRequest request, boolean open) {
        ExchangeRequestStatus status = request.getStatus();
        card.setStyleName("chat-request");
        card.addStyleName(STATUS_STYLE_PREFIX + status.name().toLowerCase());
        card.setStyleName("chat-request-open", open);

        FlowPanel header = new FlowPanel();
        header.setStyleName("chat-request-header");
        Lesson lesson = request.getLesson();
        if (lesson != null) {
            header.add(createRow("Lezione", new Label(LessonDates.toText(lesson))));
        }
        Label badge = new Label(status.getLabel());
        badge.setStyleName("chat-request-badge");
        header.add(badge);
        card.add(header);

        card.add(createRow("Competenze di interesse", createTags(request.getInterestedSkills())));
        card.add(createRow("Competenze offerte", createTags(request.getOfferedSkills())));
        initWidget(card);
    }

    /** Evidenzia la richiesta selezionata dalla navigazione. */
    void setSelected(boolean selected) {
        card.setStyleName("chat-request-selected", selected);
    }

    /** Crea una riga della scheda: una didascalia con sotto il contenuto. */
    private static Widget createRow(String caption, Widget content) {
        FlowPanel row = new FlowPanel();
        row.setStyleName("chat-request-row");
        Label captionLabel = new Label(caption);
        captionLabel.setStyleName("chat-request-caption");
        row.add(captionLabel);
        row.add(content);
        return row;
    }

    /** Crea i tag come chip; senza tag mostra «Nessuna». */
    private static Widget createTags(List<Tag> tags) {
        return tags == null || tags.isEmpty() ? new Label(NONE_TEXT) : new TagChips(tags);
    }

    /**
     * Aggiunge un'azione, a destra in fondo alla scheda, come {@code NoticeBox.addAction}.
     * @param text   il testo dell'azione per l'utente
     * @param action l'azione eseguita al clic
     * @implSpec serve solo alla <i>richiesta aperta</i>
     */
    void addAction(String text, Runnable action) {
        if (actions == null) {
            actions = new FlowPanel();
            actions.setStyleName("chat-request-actions");
            card.add(actions);
        }
        actions.add(new ActionLink(text, action));
    }
}
