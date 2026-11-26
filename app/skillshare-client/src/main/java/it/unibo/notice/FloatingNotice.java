package it.unibo.notice;

import com.google.gwt.dom.client.Document;
import com.google.gwt.dom.client.Element;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.ui.RootPanel;

/**
 * Riquadro sopra tutto: sta ancorato in alto alla finestra e non sposta il layout della pagina.
 * <p>
 * Non va aggiunto alla pagina: compare da solo in uno strato proprio. Entra come {@link InlineNotice}, dal bordo della
 * finestra più vicino. Senza chiusura automatica ha un collegamento «Chiudi».
 * </p>
 * @implNote Lo strato non fa parte di {@code RootPanel.get()}: il riquadro resta visibile anche se la pagina cambia, ad
 * esempio per confermare un'operazione dopo il passaggio alla pagina successiva.
 */
public class FloatingNotice implements Notice {
    private static final String CLOSE_TEXT = "Chiudi";
    private static final String LAYER_ID = "notice-layer";
    private static RootPanel layer;

    private final NoticeBox box;
    private final Timer autoHide = new Timer() {
        @Override
        public void run() {
            setShown(false);
        }
    };
    private int autoHideMillis;
    private boolean closeAction;

    /**
     * Crea il riquadro, nascosto.
     * @param box il riquadro da presentare
     */
    public FloatingNotice(NoticeBox box) {
        this.box = box;
        box.addStyleName("notice-floating");
        box.getElement().setAttribute("role", "alert");
    }

    /** Strato che contiene i riquadri sovrapposti, creato alla prima richiesta. */
    private static RootPanel getLayer() {
        if (layer == null) {
            Element element = Document.get().createDivElement();
            element.setId(LAYER_ID);
            element.setClassName("notice-layer");
            Document.get().getBody().appendChild(element);
            layer = RootPanel.get(LAYER_ID);
        }
        return layer;
    }

    /**
     * Fa sparire il riquadro dopo un certo tempo; per default resta finché non lo si chiude.
     * @param millis i millisecondi, 0 per non chiuderlo da solo
     * @return questo riquadro
     */
    public FloatingNotice setAutoHide(int millis) {
        this.autoHideMillis = millis;
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public void setShown(boolean shown) {
        autoHide.cancel();
        if (!shown) {
            box.removeFromParent();
            return;
        }
        if (!box.isAttached()) {
            getLayer().add(box);
        }
        if (autoHideMillis > 0) {
            autoHide.schedule(autoHideMillis);
        } else if (!closeAction) {
            box.addAction(CLOSE_TEXT, () -> setShown(false));
            closeAction = true;
        }
        box.playEntrance();
    }
}
