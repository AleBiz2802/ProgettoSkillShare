package it.unibo.control;

import com.google.gwt.user.client.ui.Anchor;

/** Collegamento che esegue un'azione al clic, nello stile {@code link}. */
public class ActionLink extends Anchor {

    /**
     * Crea il collegamento.
     * @param text   il testo del collegamento
     * @param action l'azione eseguita al clic
     */
    public ActionLink(String text, Runnable action) {
        super(text);
        setStyleName("link");
        addClickHandler(event -> action.run());
    }
}
