package it.unibo.routing;

import com.google.gwt.user.client.History;
import com.google.gwt.user.client.rpc.AsyncCallback;

import it.unibo.App;
import it.unibo.Session;
import it.unibo.layout.AppShell;
import it.unibo.profile.User;

import java.util.function.Consumer;

/**
 * Decide in quale pagina si trova l'utente
 * <p>Conseriva il token della pagina attuale e di quella precedente, e il numero della navigazione in corso.</p>
 * <p>
 * Si muove con i metodi {@code navigate*} o con i pulsanti Indietro e Avanti del browser. <br> Prima di lasciare una
 * pagina chiede conferma delle modifiche non salvate ({@link FormGuard}); la pagina nuova si mostra con
 * {@link PageHost}, e per le rotte riservate dopo aver chiesto l'utente corrente ({@link Session}): se non c'è, mostra
 * il login.
 * </p>
 * @see App
 */
public final class Router {
    /** Token della pagina corrente */
    private static String currentToken;
    /** Token della pagina da cui si è arrivati a quella corrente; {@code null} se non c'è */
    private static String previousToken;
    private static int navigationRequest = 0;

    private Router() {
    }

    /** Restituisce il numero della navigazione corrente. */
    public static int getNavigationRequest() {
        return navigationRequest;
    }

    /**
     * Naviga verso una pagina senza parametri.
     * @see App#navigate(Route)
     */
    public static boolean navigate(Route page) {
        return navigateToken(page.token(), null);
    }

    /**
     * Naviga verso una pagina senza parametri e, una volta mostrata, esegue un'azione sulla cornice.
     * @see App#navigate(Route, Consumer)
     */
    public static boolean navigate(Route page, Consumer<AppShell> afterShow) {
        return navigateToken(page.token(), afterShow);
    }

    /** Naviga verso una pagina con parametro. */
    public static boolean navigate(Route page, String parameter) {
        return navigateToken(page.token(parameter), null);
    }

    /**
     * Torna alla pagina da cui si è arrivati, se è riservata agli utenti autenticati; altrimenti naviga verso
     * {@code fallback}.
     * @param fallback  pagina da aprire quando non c'è una pagina precedente riservata; {@code null} per la rotta
     *                  predefinita
     * @param afterShow azione da eseguire sulla cornice dopo aver mostrato la pagina, o {@code null}
     * @return {@code false} se l'utente ha rifiutato di abbandonare un modulo con modifiche non salvate
     */
    public static boolean navigateBack(Route fallback, Consumer<AppShell> afterShow) {
        Route target = fallback == null ? Route.DEFAULT_ROUTE : fallback;
        boolean hasReservedPreviousPage = previousToken != null && Route.fromToken(previousToken).requiresLogin();
        return navigateToken(hasReservedPreviousPage ? previousToken : target.token(), afterShow);
    }

    /**
     * Mostra di nuovo la pagina corrente, con i dati e l'utente aggiornati dal server.
     * @see App#refresh()
     */
    public static void refresh() {
        FormGuard.leave();
        show(currentToken, null);
    }

    /**
     * Avvia la navigazione: ascolta i pulsanti Indietro e Avanti e mostra la pagina dell'URL con cui si è aperta
     * l'applicazione.
     */
    public static void start() {
        // Protegge GWT dagli URL con codifica malformata: prima di ogni uso della cronologia.
        installHistoryFragmentGuard();
        History.addValueChangeHandler(event -> {
            if (!open(event.getValue(), false, null)) {
                History.newItem(currentToken, false);
            }   // Ripristina il token precedente: l'utente ha annullato
        });
        currentToken = History.getToken();
        show(currentToken, null);
    }

    /**
     * Naviga utilizzando il token completo, mantenendo gli eventuali parametri.
     * @param afterShow azione da eseguire sulla cornice dopo aver mostrato la pagina; {@code null} per nessuna
     */
    private static boolean navigateToken(String token, Consumer<AppShell> afterShow) {
        return open(token, true, afterShow);
    }

    /**
     * Lascia la pagina corrente, se l'utente conferma, e mostra quella del token.
     * @param addToHistory {@code true} per aggiungere il token alla cronologia del browser; {@code false} se c'è già,
     *                     perché si è arrivati con Indietro o Avanti
     * @param afterShow    azione da eseguire sulla cornice dopo aver mostrato la pagina; {@code null} per nessuna
     * @return {@code true} se la pagina si mostra o è già quella corrente; <br> {@code false} se l'utente ha rifiutato
     * di abbandonare un modulo con modifiche non salvate
     * @implNote Il numero di navigazione cresce in {@link #show(String, Consumer)}
     */
    private static boolean open(String token, boolean addToHistory, Consumer<AppShell> afterShow) {
        if (token.equals(currentToken)) {
            return true;
        }
        if (!FormGuard.confirmLeave()) {
            return false;
        }
        FormGuard.leave();
        changeCurrentToken(token);
        if (addToHistory) {
            History.newItem(token, false);
        }
        show(token, afterShow);
        return true;
    }

    /**
     * Registra il cambio di pagina: la pagina corrente diventa la precedente.
     * @implNote Se la nuova pagina è la stessa rotta della corrente (ad esempio da {@code modify-profile} a
     * {@code modify-profile/tags}), la pagina precedente non cambia: tornare indietro non deve riportare alla stessa
     * pagina.
     */
    private static void changeCurrentToken(String newToken) {
        if (Route.fromToken(newToken) != Route.fromToken(currentToken)) {
            previousToken = currentToken;
        }
        currentToken = newToken;
    }

    /**
     * Mostra la pagina a cui porta il token; per le rotte riservate chiede prima l'utente corrente.
     * @param afterShow azione da eseguire sulla cornice dopo aver mostrato la pagina, o {@code null}; ignorata dalle
     *                  pagine senza cornice
     * @implNote Se nel frattempo l'utente ha cambiato pagina, la risposta si ignora. Se l'utente non c'è, o la
     * richiesta fallisce, mostra il login.
     */
    private static void show(String token, Consumer<AppShell> afterShow) {
        Route page = Route.fromToken(token);
        int requestId = ++navigationRequest;
        if (!page.requiresLogin()) {
            PageHost.show(page, token, null, afterShow);
            return;
        }
        Session.currentUser(new AsyncCallback<>() {

            @Override
            public void onSuccess(User user) {
                if (requestId != navigationRequest) {
                    return;
                }
                if (!PageHost.show(page, token, user, afterShow)) {
                    showLogin();
                }
            }

            @Override
            public void onFailure(Throwable caught) {
                if (requestId != navigationRequest) {
                    return;
                }
                showLogin();
            }
        });
    }

    /** Mostra la pagina di login e aggiorna il token. */
    private static void showLogin() {
        ++navigationRequest;
        FormGuard.leave();
        currentToken = Route.LOGIN.token();

        History.replaceItem(currentToken, false);
        PageHost.show(Route.LOGIN, currentToken, null, null);
    }

    /**
     * Protegge la lettura dei frammenti URL malformati prima che vengano elaborati da GWT History.
     * <p>Mantiene lo stato della cronologia corrente senza aggiungere nuove voci.</p>
     */
    private static native void installHistoryFragmentGuard() /*-{

		function normalizeFragment() {
			var hash = $wnd.location.hash;
			try {
				$wnd.decodeURI(
					hash.substring(1).replace("%23", "#")
				);
			} catch (error) {
				if (!(error instanceof $wnd.URIError)) {
					throw error;
				}
				var href = $wnd.location.href;
				var fragmentStart = href.indexOf("#");
				var safeHash = hash.replace(/%/g, "%25");

				$wnd.history.replaceState(
					$wnd.history.state,
					"",
					href.substring(0, fragmentStart) + safeHash
				);
			}
		}

		normalizeFragment();
		$wnd.addEventListener(
			"hashchange",
			normalizeFragment,
			true
		);
	}-*/;
}
