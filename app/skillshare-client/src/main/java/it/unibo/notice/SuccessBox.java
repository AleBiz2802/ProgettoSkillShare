package it.unibo.notice;

import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.Widget;

/** Esito positivo di un'operazione. */
public class SuccessBox extends NoticeBox {

    /** Crea il riquadro vuoto, a cui aggiungere il messaggio. */
    public SuccessBox() {
        super("success-box");
    }

    /**
     * Crea il riquadro.
     * @param message il messaggio da mostrare
     */
    public SuccessBox(String message) {
        super("success-box", new Label(message));
    }

    /**
     * Crea il riquadro con un messaggio composto, ad esempio con un titolo e un riepilogo su più righe.
     * @param content il messaggio da mostrare
     */
    public SuccessBox(Widget content) {
        super("success-box", content);
    }
}
