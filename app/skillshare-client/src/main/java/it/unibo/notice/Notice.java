package it.unibo.notice;

/**
 * Riquadro che si può mostrare e nascondere, con un certo posizionamento nella pagina.
 * <p>
 * Chi lo usa decide il {@link NoticeBox} da mostrare e sceglie come presentarlo: {@link InlineNotice} lo lascia nel
 * layout della pagina, {@link FloatingNotice} lo mostra sopra tutto, senza spostare nulla.
 * </p>
 */
public interface Notice {

    /**
     * Mostra o nasconde il riquadro.
     * @param shown {@code true} per mostrarlo
     */
    void setShown(boolean shown);
}
