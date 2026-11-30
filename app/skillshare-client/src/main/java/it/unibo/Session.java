package it.unibo;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;

import it.unibo.notice.ErrorBox;
import it.unibo.notice.ErrorMessages;
import it.unibo.notice.FloatingNotice;
import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import it.unibo.profile.AuthService;
import it.unibo.profile.AuthServiceAsync;
import it.unibo.profile.User;
import it.unibo.routing.FormGuard;
import it.unibo.routing.Route;
import it.unibo.routing.Router;

/**
 * Sessione dell'utente: uscita dall'account, utente corrente e sessione scaduta.
 * <p>
 * La sessione sta sul server: il client non ne conserva copia e a ogni pagina riservata chiede l'utente corrente, così
 * scopre subito una sessione scaduta.
 * </p>
 * @see App
 */
public final class Session {

    private Session() {
    }

    /**
     * Esce dall'account e porta alla pagina di login.
     * <p>
     * Prima chiede conferma delle eventuali modifiche non salvate del modulo aperto: se l'utente annulla, resta nel
     * modulo con i valori e la sessione aperta. Se il logout fallisce, resta nella stessa pagina con un avviso.
     * </p>
     */
    public static void logout() {
        if (!FormGuard.confirmLeave()) {
            return;
        }
        AuthServiceAsync auth = GWT.create(AuthService.class);
        auth.logout(new AppCallback<>() {

            @Override
            public void onSuccess(Void result) {
                FormGuard.leave();
                Router.navigate(Route.LOGIN);
            }

            @Override
            protected void onError(Throwable caught) {
                new FloatingNotice(new ErrorBox(ErrorMessages.GENERIC_ERROR)).setShown(true);
            }
        });
    }

    /**
     * Chiede al server l'utente della sessione corrente.
     * @param callback riceve l'utente, o {@code null} se non c'è una sessione
     */
    public static void currentUser(AsyncCallback<User> callback) {
        AuthServiceAsync auth = GWT.create(AuthService.class);
        auth.currentUser(callback);
    }

    /**
     * Verifica se una chiamata RPC è fallita perché l'utente non è più autenticato.
     * @return {@code true} se l'utente è stato reindirizzato alla pagina di login, {@code false} altrimenti
     */
    public static boolean redirectIfSessionExpired(Throwable caught) {
        if (caught instanceof AuthException authException && authException.getError() == AuthError.NOT_AUTHENTICATED) {
            return Router.navigate(Route.LOGIN);
        }
        return false;
    }
}
