package it.unibo.chat;

import com.google.gwt.dom.client.Element;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.event.dom.client.KeyDownEvent;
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
 * <p>La scheda si può rendere selezionabile con {@link #setOnSelect(Runnable)}: la richiesta selezionata mostra i suoi
 * aggiornamenti in {@link RequestUpdatesPanel}.</p>
 */
class RequestCard extends Composite {
    private static final String STATUS_STYLE_PREFIX = "request-status-";
    private static final String NONE_TEXT = "Nessuna";

    private final FlowPanel card = new FlowPanel();
    private FlowPanel actions;
    private boolean selectable;

    /**
     * Crea la scheda.
     * @param request la richiesta da mostrare
     * @param open    {@code true} se è la <i>Richiesta aperta</i>: viene evidenziata
     */
    RequestCard(ExchangeRequest request, boolean open) {
        ExchangeRequestStatus status = request.getStatus();
        card.setStyleName("chat-request");
        card.addStyleName(statusStyle(status));
        card.setStyleName("chat-request-open", open);

        FlowPanel header = new FlowPanel();
        header.setStyleName("chat-request-header");
        Lesson lesson = request.getLesson();
        if (lesson != null) {
            header.add(createRow("Lezione", new Label(LessonDates.toText(lesson))));
        }
        header.add(createBadge(status));
        card.add(header);

        card.add(createRow("Competenze di interesse", createTags(request.getInterestedSkills())));
        card.add(createRow("Competenze offerte", createTags(request.getOfferedSkills())));
        initWidget(card);
    }

    /** @return lo stile che dà ai suoi elementi i colori dello stato */
    static String statusStyle(ExchangeRequestStatus status) {
        return STATUS_STYLE_PREFIX + status.name().toLowerCase();
    }

    /** @return il badge dello stato, del colore dello stato se l'elemento che lo contiene ha {@link #statusStyle} */
    static Label createBadge(ExchangeRequestStatus status) {
        Label badge = new Label(status.getLabel());
        badge.setStyleName("chat-request-badge");
        return badge;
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

    /** Evidenzia la richiesta selezionata: dalla navigazione o dall'utente. */
    void setSelected(boolean selected) {
        card.setStyleName("chat-request-selected", selected);
    }

    /**
     * Rende la scheda selezionabile con il clic o con <i>Invio</i> dopo averla raggiunta con {@code Tab}
     * @param onSelect l'azione eseguita alla selezione
     */
    void setOnSelect(Runnable onSelect) {
        selectable = true;
        card.addStyleName("chat-request-selectable");
        card.getElement().setTabIndex(0);

        card.addDomHandler(event -> {
            Element target = Element.as(event.getNativeEvent().getEventTarget());

            if (actions == null || !actions.getElement().isOrHasChild(target)) {
                onSelect.run(); // clic sulla scheda, solo se non è sulle azioni
            }
        }, ClickEvent.getType());

        card.addDomHandler(event -> {
            int key = event.getNativeKeyCode();
            boolean onCard = Element.as(event.getNativeEvent().getEventTarget()) == card.getElement();

            if (onCard && (key == KeyCodes.KEY_ENTER)) {
                onSelect.run();
            }
        }, KeyDownEvent.getType());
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
