package it.unibo.layout;

import com.google.gwt.dom.client.Element;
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
 * Il riquadro può essere chiuso con {@link #hide()}, con un clic su un'azione o, se mostrato con
 * {@link #showBelow(Widget)}, con un clic fuori.
 * <br> Il riquadro si mostra in uno
 * di due modi:
 * </p>
 * <ul>
 *     <li> {@link #showCentered()}: al centro della finestra, modale e con il glass; non si chiude con un clic fuori; </li>
 *     <li> {@link #showBelow(Widget)}: sotto un widget, senza glass; si chiude con un clic fuori. </li>
 * </ul>
 * @implNote Il riquadro contiene un {@link PopupPanel}, agganciato a {@code RootPanel}: quando {@code App} svuota
 * {@code RootPanel} per cambiare pagina, il riquadro aperto viene chiuso.
 */
public class Overlay {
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
     * Crea il riquadro, chiuso.
     * @param content il contenuto del riquadro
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
     * @param action l'azione eseguita al clic, dopo la chiusura del riquadro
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
     * Mostra il riquadro al centro della finestra, modale e con il glass: si chiude solo con {@link #hide()} o con
     * un'azione.
     */
    public void showCentered() {
        popup.setAutoHideEnabled(false);
        popup.setModal(true);
        popup.setGlassEnabled(true);
        popup.center();
    }

    /**
     * Mostra il riquadro sotto un widget (asse y), senza glass: si chiude con un clic fuori, con {@link #hide()} o con
     * un'azione.
     * @param anchor il widget sotto cui si apre il riquadro
     */
    public void showBelow(Widget anchor) {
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
        popup.showRelativeTo(anchor);
    }

    /** Chiude il riquadro; non fa nulla se è già chiuso. */
    public void hide() {
        popup.hide();
    }
}
