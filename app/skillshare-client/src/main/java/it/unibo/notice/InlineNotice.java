package it.unibo.notice;

import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;

/**
 * Riquadro nel layout della pagina: occupa il suo posto tra gli altri elementi.
 * <p>
 * Nascosto mantiene lo spazio, così il contenuto vicino non si sposta quando compare. Entra scorrendo dal bordo della
 * finestra più vicino, a meno che non si disattivi con {@link #setAnimated(boolean)}.
 * </p>
 * <p>
 * Il contenitore del riquadro ne ritaglia l'entrata, che quindi parte dal bordo della colonna in cui si trova. Per farlo
 * entrare dal bordo della finestra la pagina va avvolta in un pannello con lo stile {@code form-page}, che ritaglia al
 * posto del contenitore.
 * </p>
 */
public class InlineNotice extends Composite implements Notice {
    private final NoticeBox box;
    private boolean animated = true;

    /**
     * Crea il riquadro, mostrato.
     * @param box il riquadro da presentare
     */
    public InlineNotice(NoticeBox box) {
        this.box = box;
        FlowPanel host = new FlowPanel();
        host.setStyleName("notice-host");
        host.add(box);
        initWidget(host);
    }

    /**
     * Attiva o disattiva l'entrata animata, attiva per default.
     * @param animated {@code true} per l'entrata animata
     * @return questo riquadro
     */
    public InlineNotice setAnimated(boolean animated) {
        this.animated = animated;
        return this;
    }

    /** {@inheritDoc} Il riquadro deve essere già nella pagina per poter entrare animato. */
    @Override
    public void setShown(boolean shown) {
        if (!shown) {
            box.addStyleName("notice-hidden");
            return;
        }
        box.removeStyleName("notice-hidden");
        if (animated) {
            box.playEntrance();
        }
    }
}
