package it.unibo.notice;

import com.google.gwt.dom.client.Document;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Widget;
import it.unibo.control.ActionLink;

/**
 * Riquadro con un messaggio e, se serve, un'azione (es un link)
 * <p>
 * Il collegamento sta a destra del messaggio; se non c'è posto va a capo, restando a destra. <br> I colori sono
 * relativi al tipo di riquadro: {@link ErrorBox} per gli errori, {@link WarningBox} per gli avvisi.
 * </p>
 */
public abstract class NoticeBox extends FlowPanel {
    private static final String ENTRANCE_DURATION_VARIABLE = "--notice-entrance-duration";
    private static final String CLIPPING_STYLE = "notice-clipping";
    /** Durata di riserva, se la variabile di stile non si legge: è quella dichiarata in notice.css */
    private static final int DEFAULT_ENTRANCE_MILLIS = 700;
    /** Toglie il ritaglio della pagina quando l'entrata è finita */
    private static final Timer CLIPPING_RELEASE = new Timer() {
        @Override
        public void run() {
            Document.get().getDocumentElement().removeClassName(CLIPPING_STYLE);
        }
    };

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
     * @implNote Per la durata dell'entrata la pagina viene ritagliata in orizzontale ({@code notice-clipping}), così il
     * riquadro che parte da fuori finestra non fa comparire barre di scorrimento.
     */
    void playEntrance() {
        removeStyleName("notice-entering"); // una nuova entrata riparte da zero, senza la transizione della precedente
        clipPageDuringEntrance();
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

    /** Ritaglia la pagina in orizzontale finché l'entrata non è finita; entrate ravvicinate prolungano il ritaglio. */
    private static void clipPageDuringEntrance() {
        Document.get().getDocumentElement().addClassName(CLIPPING_STYLE);
        CLIPPING_RELEASE.schedule(entranceMillis());
    }

    /**
     * @return la durata dell'entrata in millisecondi, letta dalla variabile di stile
     * {@value #ENTRANCE_DURATION_VARIABLE}
     */
    private static int entranceMillis() {
        String value = readStyleVariable(ENTRANCE_DURATION_VARIABLE).trim();
        try {
            if (value.endsWith("ms")) {
                return (int) Math.ceil(Double.parseDouble(value.substring(0, value.length() - 2)));
            }
            if (value.endsWith("s")) {
                return (int) Math.ceil(Double.parseDouble(value.substring(0, value.length() - 1)) * 1000);
            }
        } catch (NumberFormatException e) {
            // valore non leggibile: si usa la durata di riserva
        }
        return DEFAULT_ENTRANCE_MILLIS;
    }

    private static native String readStyleVariable(String name) /*-{
        return $wnd.getComputedStyle($doc.documentElement).getPropertyValue(name);
    }-*/;
}
