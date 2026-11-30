package it.unibo;

import com.google.gwt.user.client.rpc.AsyncCallback;
import it.unibo.routing.Router;

/**
 * Callback di base delle chiamate RPC del client.
 * <p>
 * Ignora le risposte superate (arrivate dopo che l'utente ha lasciato la pagina) e gestisce la sessione scaduta: gli
 * errori che restano arrivano a {@link #onError(Throwable)}.
 * </p>
 * @param <T> tipo di ritorno della chiamata
 * @implSpec Va creata a ogni chiamata: <br> il numero di navigazione si legge alla creazione (una callback riutilizzata
 * avrebbe quello della prima chiamata).
 * @see App#redirectIfSessionExpired(Throwable)
 */
public abstract class AppCallback<T> implements AsyncCallback<T> {
    private final int navigationRequest = Router.getNavigationRequest();

    /**
     * Indica se la risposta è superata e va ignorata.
     * <p> Ade esempio se l'utente ha cambiato pagina dalla creazione della callback. </p>
     * @return {@code true} se la risposta va ignorata
     */
    protected boolean isOutdated() {
        return navigationRequest != Router.getNavigationRequest();
    }

    /**
     * Gestisce il fallimento della chiamata
     * <p> Se la sessione è scaduta torna al login con {@link Session#redirectIfSessionExpired(Throwable)}, altrimenti
     * {@link #onError(Throwable)}. </p>
     * @implSpec Se la sessione è scaduta ma l'utente annulla la conferma di abbandono di un modulo con modifiche non
     * salvate, non c'è reindirizzamento e la pagina resta: {@code onError} deve lasciarla utilizzabile.
     */
    @Override
    public final void onFailure(Throwable caught) {
        if (isOutdated() || Session.redirectIfSessionExpired(caught)) {
            return;
        }
        onError(caught);
    }

    /**
     * Gestisce l'errore di una risposta non superata e che non ha portato al login.
     * @param caught errore restituito dalla chiamata
     */
    protected abstract void onError(Throwable caught);
}