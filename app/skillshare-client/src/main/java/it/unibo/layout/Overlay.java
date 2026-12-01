package it.unibo.layout;

import com.google.gwt.dom.client.Element;
import com.google.gwt.dom.client.Style;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.ui.*;
import it.unibo.control.ActionLink;

/**
 * Riquadro di overlay che mostra un contenuto qualsiasi sopra la pagina, con una barra delle azioni sotto il
 * contenuto.
 * <p>
 * {@link #addAction(String, Runnable)} permette di aggiungere delle <i>azioni</i> .
 * </p>
 * <p>
 * L'overlay può essere chiuso con {@link #hide()}, con un clic su un'azione o, se mostrato con
 * {@link #showBelow(Widget)}, {@link #showBelowAtRightEdge(Widget)} o
 * {@link #showBelowAtLeftEdge(Widget, Widget, Widget)}, con un clic fuori.
 * <br> Il riquadro si mostra in uno
 * di quattro modi:
 * </p>
 * <ul>
 *     <li> {@link #showCentered()}: al centro della finestra, modale e con il glass; non si chiude con un clic fuori; </li>
 *     <li> {@link #showBelow(Widget)}: sotto un widget, senza glass; si chiude con un clic fuori; </li>
 *     <li> {@link #showBelowAtRightEdge(Widget)}: sotto un widget e attaccato al bordo destro della pagina, senza
 *     glass; si chiude con un clic fuori; </li>
 *     <li> {@link #showBelowAtLeftEdge(Widget, Widget, Widget)}: attaccato al bordo sinistro della pagina e al bordo inferiore
 *     di un widget (l'intestazione), senza glass; si chiude con un clic fuori. </li>
 * </ul>
 * @implNote L'overlay contiene un {@link PopupPanel}, agganciato a {@code RootPanel}: quando {@code PageHost} svuota
 * {@code RootPanel} per cambiare pagina, l'overlay aperto viene chiuso.
 * @implSpec Le presentazioni si possono alternare sullo stesso overlay, anche se è già aperto: ognuna parte da uno
 * stato neutro, senza stile, posizione o glass lasciati dalla precedente.
 */
public class Overlay {
    private static final String RIGHT_EDGE_STYLE = "overlay-right-edge";
    private static final String LEFT_EDGE_STYLE = "overlay-left-edge";
    private static final String MIN_WIDTH_PROPERTY = "minWidth";

    static {
        StyleInjector.inject(LayoutResources.INSTANCE.overlayCss().getText());
    }

    private final PopupPanel popup = new PopupPanel();
    private final FlowPanel actions = new FlowPanel();
    /**
     * Elemento su cui un clic non chiude il riquadro di overlay; corrisponde al widget passato all'ultima chiamata a
     * {@link #showBelow(Widget)}
     */
    private Element anchorPartner;

    /**
     * Crea il riquadro di overlay, chiuso.
     * @param content il contenuto dell'overlay
     */
    public Overlay(IsWidget content) {
        actions.setStyleName("overlay-actions");
        actions.setVisible(false);

        FlowPanel box = new FlowPanel();
        box.setStyleName("overlay-box");
        box.add(content);
        box.add(actions);

        popup.setStyleName("overlay");
        popup.setGlassStyleName("overlay-glass");
        popup.setWidget(box);
    }

    /**
     * Aggiunge un'azione alla <i>barra delle azioni</i>.
     * @param text   il testo dell'azione
     * @param action l'azione eseguita al clic, dopo la chiusura dell'overlay
     * @return il <i>componente fisico dell'azione</i>
     * @implSpec {@link UIObject} permette di ridefinire lo stile del <i>componente fisico dell'azione</i>
     */
    public UIObject addAction(String text, Runnable action) {
        ActionLink link = new ActionLink(text, () -> {
            hide();
            action.run();
        });
        actions.add(link);
        actions.setVisible(true);
        return link;
    }

    /**
     * Mostra l'overlay al centro della finestra, modale e con il glass: si chiude solo con {@link #hide()} o con
     * un'azione.
     */
    public void showCentered() {
        reset();
        popup.setAutoHideEnabled(false);
        popup.setModal(true);
        popup.setGlassEnabled(true);
        popup.center();
    }

    /**
     * Mostra l'overlay sotto un widget (asse y), senza glass: si chiude con un clic fuori, con {@link #hide()} o con
     * un'azione.
     * @param anchor il widget sotto cui si apre il l'overlay
     */
    public void showBelow(Widget anchor) {
        reset();
        prepareBelow(anchor);
        popup.showRelativeTo(anchor);
    }

    /**
     * Mostra l' overlay sotto un widget (asse y) e attaccato al bordo destro della pagina, senza glass: si chiude con
     * un clic fuori, con {@link #hide()} o con un'azione.
     * @param anchor il widget sotto cui si apre l' overlay
     */
    public void showBelowAtRightEdge(Widget anchor) {
        reset();
        popup.addStyleName(RIGHT_EDGE_STYLE);
        prepareBelow(anchor);
        popup.setPopupPositionAndShow((width, height) -> {
            popup.setPopupPosition(0, anchor.getAbsoluteTop() + anchor.getOffsetHeight());
            popup.getElement().getStyle().clearLeft();
        });
    }

    /**
     * Mostra l' overlay attaccato al bordo sinistro della pagina e al bordo inferiore di un widget, senza glass
     * <p> l' overlay ha la larghezza del suo contenuto, ma arriva almeno fino al bordo destro di {@code reach} </p>
     * @param anchor il widget che apre l' overlay
     * @param edge   il widget sotto cui si attacca l' overlay
     * @param reach  il widget fino al cui bordo destro arriva almeno l' overlay (es il logo nell'header con la Shell)
     */
    public void showBelowAtLeftEdge(Widget anchor, Widget edge, Widget reach) {
        reset();
        popup.addStyleName(LEFT_EDGE_STYLE);
        prepareBelow(anchor);
        popup.setPopupPositionAndShow((width, height) -> {
            popup.setPopupPosition(0, edge.getAbsoluteTop() + edge.getOffsetHeight());
            popup.getElement()
                    .getStyle()
                    .setProperty(MIN_WIDTH_PROPERTY, reach.getAbsoluteLeft() + reach.getOffsetWidth(), Style.Unit.PX);
        });
    }

    /** @param style il nome dello stile da aggiungere all'overlay */
    public void addStyleName(String style) {
        popup.addStyleName(style);
    }

    /**
     * Porta l'overlay allo stato neutro, prima di una nuova presentazione.
     * @implNote Se è già aperto lo chiude
     */
    private void reset() {
        popup.hide();
        popup.removeStyleName(RIGHT_EDGE_STYLE);
        popup.removeStyleName(LEFT_EDGE_STYLE);
        Style style = popup.getElement().getStyle();
        style.clearLeft();
        style.clearTop();
        style.clearProperty(MIN_WIDTH_PROPERTY);
    }

    /** Imposta la presentazione sotto un widget: senza glass, non modale, chiuso da un clic fuori (non sul widget). */
    private void prepareBelow(Widget anchor) {
        if (anchorPartner != anchor.getElement()) {
            if (anchorPartner != null) {
                popup.removeAutoHidePartner(anchorPartner);
            }
            anchorPartner = anchor.getElement();
            popup.addAutoHidePartner(anchorPartner);
        }
        popup.setAutoHideEnabled(true);
        popup.setModal(false);
        popup.setGlassEnabled(false);
    }

    /** @return {@code true} se l'overlay è aperto */
    public boolean isShowing() {
        return popup.isShowing();
    }

    /** Chiude l'overlay; non fa nulla se è già chiuso. */
    public void hide() {
        popup.hide();
    }
}
