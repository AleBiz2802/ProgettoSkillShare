package it.unibo;

import com.google.gwt.core.client.EntryPoint;
import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.History;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.AcceptsOneWidget;
import com.google.gwt.user.client.ui.RootPanel;

import it.unibo.layout.AppShell;
import it.unibo.profile.*;

public class App implements EntryPoint {
    private static final String UNSAVED_CHANGES_MESSAGE = "Ci sono modifiche non salvate. Vuoi uscire senza salvarle?";
    /** Contenitore delle pagine senza cornice */
    private static final AcceptsOneWidget ROOT_DOCUMENT = widget -> RootPanel.get().add(widget);
    private static HasChanges formListener;
    private static String currentToken;
    private static int navigationRequest = 0;

    /**
     * Restituisce l'identificativo della navigazione corrente.
     * <p> Permette alle pagine di ignorare risposte RPC obsolete. </p>
     */
    public static int getNavigationRequest() {
        return navigationRequest;
    }

    /** Registra il modulo attualmente aperto. */
    public static void setFormListener(HasChanges form) {
        formListener = form;
    }

    /** Rimuove il modulo registrato. */
    public static void clearFormListener() {
        formListener = null;
    }

    /** Chiede conferma prima di abbandonare un modulo con modifiche non salvate. */
    private static boolean confirmLeavingForm() {
        if (formListener != null && formListener.hasPendingChanges()) {
            return Window.confirm(UNSAVED_CHANGES_MESSAGE);
        }
        return true;
    }

    /** Naviga verso una pagina senza parametri. */
    public static boolean navigate(Route page) {
        return navigateToken(page.token());
    }

    /** Naviga verso una pagina con parametro */
    public static boolean navigate(Route page, String parameter) {
        return navigateToken(page.token(parameter));
    }

    /** Naviga utilizzando il token completo, mantenendo gli eventuali parametri. */
    private static boolean navigateToken(String token) {
        if (token.equals(currentToken)) {
            return true;
        }
        if (!confirmLeavingForm()) {
            return false;
        }
        if (formListener != null) {
            formListener.onLeave();
        }
        clearFormListener();
        ++navigationRequest;
        currentToken = token;

        History.newItem(token, false);
        RootPanel.get().clear();
        showPage(currentToken);
        return true;
    }

    /** Verifica se una chiamata RPC è fallita perché l'utente non è più autenticato. */
    public static boolean redirectIfSessionExpired(Throwable caught) {
        if (caught instanceof AuthException authException && authException.getError() == AuthError.NOT_AUTHENTICATED) {
            return navigate(Route.LOGIN);
        }
        return false;
    }

    /**
     * Mostra la pagina a cui porta il token:
     * <p> le rotte riservate agli utenti autenticati nell'area del contenuto di una
     * nuova {@link AppShell}, le altre direttamente nel documento. </p>
     */
    private static void showPage(String token) {
        Route page = Route.fromToken(token);
        int requestId = ++navigationRequest;
        if (!page.requiresLogin()) {
            page.create(null, token).show(ROOT_DOCUMENT);
            return;
        }
        AuthServiceAsync auth = GWT.create(AuthService.class);
        auth.currentUser(new AsyncCallback<>() {

            @Override
            public void onSuccess(User user) {
                if (requestId != navigationRequest) {
                    return;
                }
                if (user == null) {
                    showLogin();
                } else {
                    AppShell shell = new AppShell(user);
                    RootPanel.get().add(shell);
                    page.create(user, token).show(shell);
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
        clearFormListener();
        currentToken = Route.LOGIN.token();

        History.replaceItem(currentToken, false);
        Route.LOGIN.create(null, currentToken).show(ROOT_DOCUMENT);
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

    @Override
    public void onModuleLoad() {
        // Protegge GWT dagli URL con codifica malformata.
        installHistoryFragmentGuard();
        StyleInjector.inject(AppResources.INSTANCE.css().getText(), true);
//         Gestione dei pulsanti Indietro e Avanti.
        History.addValueChangeHandler(event -> {
            String newToken = event.getValue();
            if (newToken.equals(currentToken)) {
                return;
            }
            if (!confirmLeavingForm()) { // Ripristina il token precedente quando l'utente annulla la navigazione
                History.newItem(currentToken, false);
                return;
            }
            if (formListener != null) {
                formListener.onLeave();
            }
            clearFormListener();
            ++navigationRequest;
            currentToken = newToken;

            RootPanel.get().clear();
            showPage(currentToken);
        });
//        Conferma in caso di chiusura o ricaricamento.
        Window.addWindowClosingHandler(event -> {
            if (formListener != null && formListener.hasPendingChanges()) {
                event.setMessage(UNSAVED_CHANGES_MESSAGE);
            }
        });
//         Caricamento iniziale.
        currentToken = History.getToken();
        showPage(currentToken);
    }
}
