package it.unibo.notice;

import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.Widget;

/** Avviso che non impedisce di proseguire, o che spiega perché un'azione non è disponibile. */
public class WarningBox extends NoticeBox {

    /** Crea l'avviso vuoto, a cui aggiungere il messaggio. */
    public WarningBox() {
        super("warning-box");
    }

    /**
     * Crea l'avviso.
     * @param message il messaggio da mostrare
     */
    public WarningBox(String message) {
        super("warning-box", new Label(message));
    }

    /**
     * Crea l'avviso con un messaggio composto, ad esempio su più righe.
     * @param content il messaggio da mostrare
     */
    public WarningBox(Widget content) {
        super("warning-box", content);
    }
}
