package it.unibo.layout;

import it.unibo.routing.Route;

/** Voci del menù della cornice delle pagine autenticate, nell'ordine in cui compaiono. */
public enum MenuItem {
    ADVERTS("Pagina degli annunci", Route.ADVERTS),
    MY_ADVS("I miei annunci", Route.MY_ADVS),
    CHAT("Chat", Route.CHAT),
    RECEIVED_REQUESTS("Gestione richieste", Route.RECEIVED_REQUESTS),
    BOOKINGS("Bookings", Route.BOOKINGS);

    private final String label;
    private final Route route;

    MenuItem(String label, Route route) {
        this.label = label;
        this.route = route;
    }

    /** @return il testo della voce */
    public String getLabel() {
        return label;
    }

    /** @return la pagina a cui porta la voce */
    public Route getRoute() {
        return route;
    }
}
