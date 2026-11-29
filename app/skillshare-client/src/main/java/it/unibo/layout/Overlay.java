package it.unibo.layout;

import com.google.gwt.dom.client.Element;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.IsWidget;
import com.google.gwt.user.client.ui.PopupPanel;
import com.google.gwt.user.client.ui.Widget;

/**
 * Riquadro che mostra un contenuto qualsiasi sopra la pagina, con una barra delle azioni sotto il contenuto.
 * <p>
 * Il contenuto non sa di stare in un riquadro: è passivo, e le azioni si aggiungono con
 * {@link #addAction(String, Runnable)}. Il riquadro si mostra in uno di due modi:
 * </p>
 * <ul>
 *     <li>{@link #showCentered()}: al centro della finestra, modale e con il vetro; non si chiude con un clic fuori;</li>
 *     <li>{@link #showBelow(Widget)}: sotto un widget, senza vetro; si chiude con un clic fuori.</li>
 * </ul>
 * @implNote Il riquadro contiene un {@link PopupPanel}, agganciato a {@code RootPanel}: quando {@code App} svuota
 * {@code RootPanel} per cambiare pagina, il riquadro aperto si chiude da solo, vetro compreso.
 */
public class Overlay {
    static {
        StyleInjector.inject(LayoutResources.INSTANCE.overlayCss().getText());
    }

    private final PopupPanel popup = new PopupPanel();
    private final FlowPanel actions = new FlowPanel();
    /** Elemento su cui un clic non chiude il riquadro ancorato: l'ancora dell'ultima {@link #showBelow(Widget)} */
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
     * Aggiunge un pulsante alla barra delle azioni.
     * @param text   il testo del pulsante per l'utente
     * @param action l'azione eseguita al clic, dopo la chiusura del riquadro
     */
    public void addAction(String text, Runnable action) {
        Button button = new Button(text);
        button.setStyleName("btn");
        button.addStyleName("btn-primary");
        button.addClickHandler(event -> {
            hide();
            action.run();
        });
        actions.add(button);
        actions.setVisible(true);
    }

    /** Mostra il riquadro al centro della finestra, modale e con il vetro: si chiude solo con {@link #hide()} o con un'azione. */
    public void showCentered() {
        popup.setAutoHideEnabled(false);
        popup.setModal(true);
        popup.setGlassEnabled(true);
        popup.center();
    }

    /**
     * Mostra il riquadro sotto un widget, senza vetro: si chiude con un clic fuori, con {@link #hide()} o con
     * un'azione.
     * @param anchor il widget sotto cui si apre il riquadro
     * @implNote Un clic su {@code anchor} non chiude il riquadro: <i>mousedown</i> lo chiuderebbe e <i>click</i> lo
     * riaprirebbe. Chi vuole che l'ancora chiuda il riquadro lo fa nel suo gestore del clic.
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
