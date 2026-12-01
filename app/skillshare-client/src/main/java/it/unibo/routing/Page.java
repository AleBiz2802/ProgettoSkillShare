package it.unibo.routing;

import com.google.gwt.user.client.ui.AcceptsOneWidget;

/** Schermata dell'applicazione: il suo contenuto va nel contenitore che la ospita. */
public interface Page {

    /**
     * Costruisce la schermata e ne inserisce il contenuto in {@code container}, al posto di quello corrente.
     * @param container contenitore in cui inserire il contenuto della pagina con {@link AcceptsOneWidget#setWidget}
     */
    void show(AcceptsOneWidget container);
}
