package it.unibo.adv;

import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import it.unibo.adv.calendar.TimeSlotCalendar;
import it.unibo.exchange.ExchangeRequestAction;
import it.unibo.profile.User;
import it.unibo.review.ReviewPanel;

import java.util.function.Consumer;

/**
 * Scheda dell'annuncio per {@link AdvertsGUI}
 * <p>
 * Mostra sempre titolo, autore, competenze insegnate e controprestazione; il pulsante «Mostra dettagli» aggiunge
 * descrizione, disponibilità sul calendario settimanale e l'azione {@link ExchangeRequestAction «Richiedi scambio»}.
 * </p>
 * @implNote I dettagli si costruiscono alla prima apertura; l'azione si ricrea a ogni apertura, così verifica sempre
 * lo stato aggiornato delle richieste dell'utente.
 */
public class ExpandableAdvertCard extends AdvertCard {
    private static final String SHOW_TEXT = "Mostra dettagli";
    private static final String HIDE_TEXT = "Nascondi dettagli";

    private final User user;
    private final Advert advert;
    private final Button toggle = new Button(SHOW_TEXT);
    private final FlowPanel details = new FlowPanel();
    private final FlowPanel action = new FlowPanel();
    private boolean open;

    /**
     * Costruisce la scheda, con i dettagli chiusi.
     * @param user     utente autenticato, per verificare se può richiedere lo scambio
     * @param advert   l'annuncio da mostrare
     * @param onOpened chiamato con questa scheda quando l'utente ne apre i dettagli, per chiudere quelli delle altre
     */
    public ExpandableAdvertCard(User user, Advert advert, Consumer<ExpandableAdvertCard> onOpened, boolean showAuthor) {
        super(advert, showAuthor);
        this.user = user;
        this.advert = advert;

        toggle.setStyleName("btn");
        toggle.addClickHandler(event -> {
            setOpen(!open); // inverte lo stato ( toggle )
            if (open) { // Solo se si apre, notifica la scheda aperta in precedenza
                onOpened.accept(this); // this è la nuova scheda aperta
            }
        });
        addToHeader(toggle);
        details.setVisible(false);
        action.setStyleName("advert-card-action");
        add(details);
    }

    /**
     * Apre o chiude i dettagli.
     * @param open {@code true} per aprirli
     */
    public void setOpen(boolean open) {
        if (this.open == open) {
            return;
        }
        this.open = open;
        toggle.setText(open ? HIDE_TEXT : SHOW_TEXT);
        setStyleName("advert-card-open", open);
        details.setVisible(open);
        if (open) {
            if (details.getWidgetCount() == 0) {
                buildDetails();
            }
            action.clear();
            action.add(new ExchangeRequestAction(user, advert));
        }
    }

    /** Aggiunge ai dettagli descrizione e disponibilità; l'azione si aggiunge a ogni apertura. */
    private void buildDetails() {
        String text = advert.getDescription();
        Label description = new Label(text == null || text.trim().isEmpty() ? "Nessuna descrizione" : text);
        description.setStyleName("advert-card-description");

        details.add(createRow("Descrizione", description));
        details.add(createRow("Disponibilità", new TimeSlotCalendar(advert.getAvailability())));
        details.add(action);
         // Statistiche e recensioni dell'annuncio
        ReviewPanel reviewPanel = new ReviewPanel(advert.getId());
        details.add(reviewPanel);
       
    }
}
