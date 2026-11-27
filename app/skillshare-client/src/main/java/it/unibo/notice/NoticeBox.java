package it.unibo.notice;

import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Widget;

/**
 * Riquadro con un messaggio e, se serve, un'azione (es un link)
 * <p>
 * Il collegamento sta a destra del messaggio; se non c'è posto va a capo, restando a destra. <br> I colori sono
 * relativi al tipo di riquadro: {@link ErrorBox} per gli errori, {@link WarningBox} per gli avvisi.
 * </p>
 */
public abstract class NoticeBox extends FlowPanel {
    static {
        StyleInjector.inject(NoticeResources.INSTANCE.css().getText());
    }

    /**
     * Crea il riquadro, vuoto.
     * @param style lo stile del riquadro, che ne fissa i colori
     */
    protected NoticeBox(String style) {
        setStyleName(style);
    }

    /**
     * Crea il riquadro con il suo messaggio.
     * @param style   lo stile del riquadro, che ne fissa i colori
     * @param content il messaggio
     */
    protected NoticeBox(String style, Widget content) {
        this(style);
        add(content);
    }

    /**
     * Aggiunge un'azione, a destra del messaggio.
     * @param text   il testo dell'azione per l'utente
     * @param action l'azione eseguita al clic
     */
    public void addAction(String text, Runnable action) {
        addStyleName("notice-action");
        add(new ActionLink(text, action));
    }

    /**
     * Fa entrare il riquadro dalla posizione in cui si trova: scorre dal bordo della finestra più vicino, a destra o a
     * sinistra, calcolando la distanza che lo separa dal bordo.
     * <p>Serve a {@link InlineNotice} e {@link FloatingNotice}, che lo hanno già aggiunto alla pagina e visibile.</p>
     */
    void playEntrance() {
        removeStyleName("notice-entering"); // una nuova entrata riparte da zero, senza la transizione della precedente
        int left = getAbsoluteLeft();
        int width = getOffsetWidth();
        int windowWidth = Window.getClientWidth();
        boolean fromRight = left + width / 2 > windowWidth / 2; // entra da destra se il centro del riquadro è a destra del centro della finestra
        int shift = fromRight ? windowWidth - left : -(left + width); // distanza da percorrere per far entrare il riquadro dal bordo della finestra
        // Posizione di partenza, senza transizione; la lettura di getOffsetWidth() la applica prima che la transizione venga attivata
        getElement().getStyle().setProperty("transform", "translateX(" + shift + "px)");
        getOffsetWidth();
        addStyleName("notice-entering");
        getElement().getStyle().clearProperty("transform");
    }
}
