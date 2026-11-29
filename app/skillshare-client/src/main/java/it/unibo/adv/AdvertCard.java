package it.unibo.adv;

import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.Widget;

import it.unibo.App;
import it.unibo.Route;
import it.unibo.notice.ActionLink;
import it.unibo.skill.Tag;
import it.unibo.skill.TagChips;

import java.util.List;

/**
 * Scheda di un annuncio: titolo, autore (se richiesto), competenze insegnate e controprestazione.
 * @implSpec {@link #addToHeader(Widget)} permette di aggiungere un pulsante alla destra del titolo <br>
 * {@link #add(Widget)} può essere usato per aggiungere la descrizione dell'annuncio.
 */
class AdvertCard extends Composite {
    static {
        StyleInjector.inject(AdvertCardResources.INSTANCE.css().getText());
    }

    private final FlowPanel card = new FlowPanel();
    private final FlowPanel header = new FlowPanel();

    /**
     * Costruisce la scheda.
     * @param advert     l'annuncio da mostrare
     * @param showAuthor {@code true} per indicare l'autore sotto il titolo; serve quando l'annuncio è di un altro
     *                   utente
     */
    AdvertCard(Advert advert, boolean showAuthor) {
        card.setStyleName("advert-card");
        Label title = new Label(advert.getTitle());
        title.setStyleName("advert-card-title");
        FlowPanel heading = new FlowPanel();
        heading.add(title);
        if (showAuthor) {
            ActionLink author = new ActionLink(
                    "Annuncio di " + advert.getAuthor(),
                    () -> App.navigate(Route.VIEW_AUTHOR, advert.getAuthor())
            );

            author.addStyleName("advert-card-author");
            heading.add(author);
        }

        header.setStyleName("advert-card-header");
        header.add(heading);
        card.add(header);
        card.add(createTagRow("Competenze insegnate", advert.getTaughtSkills()));
        card.add(createTagRow("Controprestazione", advert.getRequestedSkills()));
        initWidget(card);
    }

    /**
     * Crea una riga della card composta da una didascalia con sotto il contenuto.
     * @param caption didascalia della riga
     * @param content contenuto della riga
     */
    static Widget createRow(String caption, Widget content) {
        FlowPanel row = new FlowPanel();
        row.setStyleName("advert-card-row");
        Label captionLabel = new Label(caption);
        captionLabel.setStyleName("advert-card-caption");
        row.add(captionLabel);
        row.add(content);
        return row;
    }

    /** Crea una riga con i tag come chip; senza tag mostra «Nessuna». */
    private static Widget createTagRow(String caption, List<Tag> tags) {
        boolean empty = tags == null || tags.isEmpty();
        return createRow(caption, empty ? new Label("Nessuno") : new TagChips(tags));
    }

    /** Aggiunge un widget accanto al titolo. */
    void addToHeader(Widget widget) {
        header.add(widget);
    }

    /** Aggiunge un widget sotto le competenze. */
    void add(Widget widget) {
        card.add(widget);
    }
}
