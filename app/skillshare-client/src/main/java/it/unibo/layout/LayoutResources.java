package it.unibo.layout;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/** Risorse stilistiche della cornice delle pagine e del riquadro */
interface LayoutResources extends ClientBundle {
    LayoutResources INSTANCE = GWT.create(LayoutResources.class);

    /** @return gli stili della cornice ({@link AppShell}) */
    @Source("layout.css")
    TextResource css();

    /** @return gli stili del riquadro ({@link Overlay}) */
    @Source("overlay.css")
    TextResource overlayCss();

    /**
     * @return l'icona del pulsante del menù, in SVG: il colore è quello del testo ({@code currentColor}), la dimensione
     * la fissa il CSS
     */
    @Source("hamburger.svg")
    TextResource hamburgerIcon();
}
