package it.unibo.notice;

import com.google.gwt.user.client.ui.Label;

/**
 * Riquadro con un messaggio di errore e, se serve, un collegamento per rimediare.
 * <p>Per mostrarlo e nasconderlo con entrata animata si presenta con {@link InlineNotice} o
 * {@link FloatingNotice}.</p>
 */
public class ErrorBox extends NoticeBox {
    /**
     * Crea il riquadro.
     * @param message il messaggio da mostrare
     */
    public ErrorBox(String message) {
        super("error-box", new Label(message));
    }
}
