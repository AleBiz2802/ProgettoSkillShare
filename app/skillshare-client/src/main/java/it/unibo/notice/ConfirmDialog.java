package it.unibo.notice;

import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.Widget;
import it.unibo.layout.Overlay;

import java.util.List;

/**
 * Dialogo modale per la conferma di un'operazione.
 */
public class ConfirmDialog {

    private final Overlay overlay;

    /**
     * Crea un dialogo di conferma.
     * @param message   testo mostrato all'utente
     * @param onConfirm azione da eseguire alla conferma
     */
    public ConfirmDialog(String message, Runnable onConfirm) {
        this(List.of(new Label(message)), onConfirm);
    }

    /**
     * Crea un dialogo di conferma con più elementi, ad esempio dei riquadri di avviso.
     * @param widgets   gli elementi mostrati all'utente, uno sotto l'altro
     * @param onConfirm azione da eseguire alla conferma
     */
    public ConfirmDialog(List<? extends Widget> widgets, Runnable onConfirm) {

        FlowPanel content = new FlowPanel();

        FlowPanel actions = new FlowPanel();
        actions.setStyleName("overlay-actions");

        Button confirm = new Button("Conferma");
        Button cancel = new Button("Annulla");

        actions.add(confirm);
        actions.add(cancel);

        for (Widget widget : widgets) {
            content.add(widget);
        }
        content.add(actions);

        overlay = new Overlay(content);

        confirm.addClickHandler(event -> {
            if (!overlay.isShowing()) {
                return;
            }

            confirm.setEnabled(false);
            overlay.hide();
            onConfirm.run();
        });

        cancel.addClickHandler(event -> hide());
    }

    /**
     * Mostra il dialogo al centro della finestra.
     */
    public void show() {
        overlay.showCentered();
    }

    /**
     * Chiude il dialogo senza eseguire l'operazione.
     */
    public void hide() {
        overlay.hide();
    }
}