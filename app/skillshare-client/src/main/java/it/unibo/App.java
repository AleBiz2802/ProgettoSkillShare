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
import it.unibo.notice.ErrorBox;
import it.unibo.notice.ErrorMessages;
import it.unibo.notice.FloatingNotice;
import it.unibo.profile.*;

import java.util.function.Consumer;

public class App implements EntryPoint {
    private static final String UNSAVED_CHANGES_MESSAGE = "Ci sono modifiche non salvate. Vuoi uscire senza salvarle?";
    /** Contenitore delle pagine senza cornice */
    private static final AcceptsOneWidget ROOT_DOCUMENT = widget -> RootPanel.get().add(widget);
    private static HasChanges formListener;
    private static String currentToken;
    /** Token della pagina da cui si è arrivati a quella corrente; {@code null} se non c'è */
    private static String previousToken;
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

    /**
     * @return {@code true} se l'utente ha <i>annullato l'abbandono</i> del modulo, <br> {@code false} se ha
     * <i>confermato l'abbandono</i> o il modulo non ha modifiche effettuate
     */
    private static boolean confirmLeavingForm() {
        if (formListener != null && formListener.hasPendingChanges()) {
            return !Window.confirm(UNSAVED_CHANGES_MESSAGE);
        }
        return false;
    }

    /** Lascia la pagina corrente <p> Avvisa il modulo registrato dell'abbandono e lo rimuove. </p> */
    private static void leaveCurrentPage() {
        if (formListener != null) {
            formListener.onLeave();
        }
        clearFormListener();
    }

    /** Naviga verso una pagina senza parametri. */
    public static boolean navigate(Route page) {
        return navigateToken(page.token());
    }

    /**
     * Naviga verso una pagina senza parametri e, una volta mostrata, esegue un'azione sulla cornice.
     * @param afterShow azione da eseguire sulla cornice dopo aver mostrato la pagina;
     * @return {@code false} se l'utente ha rifiutato di abbandonare un modulo con modifiche non salvate
     * @implNote L'azione vale solo per questa navigazione: <br> se la pagina è già quella <i>corrente</i>, se l'utente
     * <i>annulla</i> la conferma di abbandono o se la pagina non si mostra, viene scartata;
     * @see #showPage(String, Consumer)
     */
    public static boolean navigate(Route page, Consumer<AppShell> afterShow) {
        return navigateToken(page.token(), afterShow);
    }

    /** Naviga verso una pagina con parametro */
    public static boolean navigate(Route page, String parameter) {
        return navigateToken(page.token(parameter));
    }

    /**
     * Mostra di nuovo la pagina corrente, con i dati e l'utente aggiornati dal server.
     * @see #navigate(Route, Consumer)
     */
    public static void refresh() {
        leaveCurrentPage();
        showPage(currentToken, null);
    }

    /**
     * Chiude un modulo che sta in un riquadro, senza lasciare la pagina.
     * <p>
     * Se il modulo registrato ha modifiche non salvate chiede conferma dell'abbandono; se l'utente conferma, o non ci
     * sono modifiche, avvisa il modulo e lo rimuove.
     * </p>
     * @return {@code false} se l'utente ha rifiutato di abbandonare il modulo, che resta aperto con i valori inseriti
     */
    public static boolean dismissForm() {
        if (confirmLeavingForm()) {
            return false;
        }
        leaveCurrentPage();
        return true;
    }

    /**
     * Torna alla pagina da cui si è arrivati; se non c'è, naviga verso {@code fallback}.
     * @param fallback pagina da aprire quando non c'è una pagina precedente riservata agli utenti autenticati
     * @return {@code false} se l'utente ha rifiutato di abbandonare un modulo con modifiche non salvate
     * @see #navigateBack(Consumer)
     */
    public static boolean navigateBack(Route fallback) {
        return navigateBack(fallback, null);
    }

    /**
     * Torna alla pagina da cui si è arrivati; se non c'è, naviga verso la rotta di ripiego di
     * {@link Route#fromToken(String)}.
     * @return {@code false} se l'utente ha rifiutato di abbandonare un modulo con modifiche non salvate
     * @see #navigateBack(Consumer)
     */
    public static boolean navigateBack() {
        return navigateBack(Route.fromToken(null), null);
    }

    /**
     * Torna alla pagina da cui si è arrivati; se non c'è, naviga verso la rotta di ripiego di
     * {@link Route#fromToken(String)}.
     * @param afterShow azione da eseguire sulla cornice quando la pagina è stata mostrata, ad esempio
     *                  {@code AppShell::openProfile}; una sola volta
     * @return {@code false} se l'utente ha rifiutato di abbandonare un modulo con modifiche non salvate
     * @implNote L'azione vale solo per questa navigazione: se l'utente annulla la conferma di abbandono o la pagina non
     * si mostra, viene scartata; ricaricando o con "indietro" non si ripete.
     */
    public static boolean navigateBack(Consumer<AppShell> afterShow) {
        return navigateBack(Route.fromToken(null), afterShow);
    }

    private static boolean navigateBack(Route fallback, Consumer<AppShell> afterShow) {
        Route target = fallback == null ? Route.DEFAULT_ROUTE : fallback;
        boolean hasReservedPreviousPage = previousToken != null && Route.fromToken(previousToken).requiresLogin();
        return navigateToken(hasReservedPreviousPage ? previousToken : target.token(), afterShow);
    }

    /**
     * Esce dall'account e porta alla pagina di login.
     * <p>
     * Prima chiede conferma delle eventuali modifiche non salvate del modulo aperto: se l'utente annulla, resta nel
     * modulo con i valori e la sessione aperta. Se il logout fallisce, resta nella stessa pagina con un avviso.
     * </p>
     */
    public static void logout() {
        if (confirmLeavingForm()) {
            return;
        }
        AuthServiceAsync auth = GWT.create(AuthService.class);
        auth.logout(new AsyncCallback<>() {

            @Override
            public void onSuccess(Void result) {
                leaveCurrentPage();
                navigate(Route.LOGIN);
            }

            @Override
            public void onFailure(Throwable caught) {
                if (redirectIfSessionExpired(caught)) {
                    return;
                }
                new FloatingNotice(new ErrorBox(ErrorMessages.GENERIC_ERROR)).setShown(true);
            }
        });
    }

    /** Naviga utilizzando il token completo, mantenendo gli eventuali parametri. */
    private static boolean navigateToken(String token) {
        return navigateToken(token, null);
    }

    /**
     * Naviga utilizzando il token completo, mantenendo gli eventuali parametri.
     * @param afterShow azione da eseguire sulla cornice dopo aver mostrato la pagina; {@code null} per nessuna
     */
    private static boolean navigateToken(String token, Consumer<AppShell> afterShow) {
        if (token.equals(currentToken)) {
            return true;
        }
        if (confirmLeavingForm()) {
            return false;
        }
        leaveCurrentPage();
        ++navigationRequest;
        changeCurrentToken(token);

        History.newItem(token, false);
        showPage(currentToken, afterShow);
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
     * Verifica se una chiamata RPC è fallita perché l'utente non è più autenticato.
     * @return {@code true} se l'utente è stato reindirizzato alla pagina di login, {@code false} altrimenti
     */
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
     * @param afterShow azione da eseguire sulla cornice dopo aver mostrato la pagina, o {@code null}; ignorata dalle
     *                  pagine senza cornice
     * @implNote La pagina precedente resta visibile finché non è pronta quella nuova
     */
    private static void showPage(String token, Consumer<AppShell> afterShow) {
        Route page = Route.fromToken(token);
        int requestId = ++navigationRequest;
        if (!page.requiresLogin()) {
            RootPanel.get().clear();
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
                    RootPanel.get().clear();
                    AppShell shell = new AppShell(user);
                    RootPanel.get().add(shell);
                    page.create(user, token).show(shell);
                    if (afterShow != null) {
                        afterShow.accept(shell);
                    }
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
        leaveCurrentPage();
        currentToken = Route.LOGIN.token();

        History.replaceItem(currentToken, false);
        RootPanel.get().clear();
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
            if (confirmLeavingForm()) { // Ripristina il token precedente quando l'utente annulla la navigazione
                History.newItem(currentToken, false);
                return;
            }
            leaveCurrentPage();
            ++navigationRequest;
            changeCurrentToken(newToken);
            showPage(currentToken, null);
        });
//        Conferma in caso di chiusura o ricaricamento.
        Window.addWindowClosingHandler(event -> {
            if (formListener != null && formListener.hasPendingChanges()) {
                event.setMessage(UNSAVED_CHANGES_MESSAGE);
            }
        });
//         Caricamento iniziale.
        currentToken = History.getToken();
        showPage(currentToken, null);
    }
}
