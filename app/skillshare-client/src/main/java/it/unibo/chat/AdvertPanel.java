package it.unibo.chat;

import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import it.unibo.App;
import it.unibo.adv.Advert;
import it.unibo.adv.AdvertCard;
import it.unibo.adv.AdvertStatus;
import it.unibo.control.ActionLink;
import it.unibo.notice.WarningBox;
import it.unibo.routing.Route;

/**
 * Riquadro <i>Annuncio</i> della chat: l'{@link AdvertCard} dell'annuncio selezionato.
 * <p>
 * Nella scheda <i>Insegno</i> ha l'azione «Modifica» verso {@link Route#MODIFY_ADV}. Se l'annuncio è
 * {@link AdvertStatus#REMOVED} mostra un {@link WarningBox} «Annuncio rimosso».
 * </p>
 * @implNote Le classi {@code chat-*} sono definite in {@code chat.css}, iniettato da {@link ChatGUI}.
 */
class AdvertPanel extends Composite {
    private static final String TITLE_TEXT = "Annuncio";
    private static final String REMOVED_TEXT = "Annuncio rimosso";

    /**
     * Crea il riquadro.
     * @param advert   l'annuncio, anche rimosso
     * @param teaching {@code true} se l'annuncio è nella scheda <i>Insegno</i>, cioè dell'utente
     */
    AdvertPanel(Advert advert, boolean teaching) {
        FlowPanel panel = new FlowPanel();
        panel.setStyleName("chat-panel");
        Label title = new Label(TITLE_TEXT);
        title.setStyleName("chat-panel-title");
        FlowPanel header = new FlowPanel();
        header.setStyleName("chat-panel-header");
        header.add(title);

        boolean removed = advert.getStatus() == AdvertStatus.REMOVED;
        if (removed) {
            header.add(new WarningBox(REMOVED_TEXT));
        }
        panel.add(header);

        AdvertCard card = new AdvertCard(advert, false);
        if (teaching && !removed) {
            card.add(createActions(advert));
        }
        panel.add(card);
        initWidget(panel);
    }

    /** Crea la riga delle azioni dell'annuncio dell'utente: il collegamento «Modifica». */
    private static FlowPanel createActions(Advert advert) {
        ActionLink modify = new ActionLink("Modifica", () -> App.navigate(Route.MODIFY_ADV, advert.getId()));
        modify.setTitle("Modifica annuncio");

        FlowPanel actions = new FlowPanel();
        actions.setStyleName("advert-card-actions");
        actions.add(modify);
        return actions;
    }
}
