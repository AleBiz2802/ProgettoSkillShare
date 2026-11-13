package it.unibo;

import com.google.gwt.core.client.EntryPoint;
import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.History;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.Window;

import it.unibo.profile.*;

public class App implements EntryPoint {
    private static HasChanges formListener;
    private static Route currentPage;

    @Override
    public void onModuleLoad() {
        StyleInjector.inject(AppResources.INSTANCE.css().getText(), true);

        // Gestisce il cambio di pagina tramite History
        History.addValueChangeHandler(event -> {
            Route newPage = Route.fromToken(event.getValue());
            if (newPage == currentPage)
                return;
            if (formListener != null && formListener.hasPendingChanges()) {
                boolean confirmed = Window.confirm("Ci sono modifiche non salvate. Vuoi uscire senza salvarle?");
                if (!confirmed) {
                    History.newItem(currentPage.token(), false);
                    return;
                }
            }
            clearFormListener();
            currentPage = newPage;

            mostraPagina(newPage);
        });
        // Avvisa l'utente se chiude o aggiorna la pagina con modifiche non salvate
        Window.addWindowClosingHandler(event -> {
            if (formListener != null && formListener.hasPendingChanges())
                event.setMessage("Ci sono modifiche non salvate. Vuoi uscire senza salvarle?");
        });
        currentPage = Route.fromToken(History.getToken());
        mostraPagina(currentPage);
    }

    /**
     * Registra il modulo attualmente aperto
     * @param form modulo da controllare
     */
    public static void setFormListener(HasChanges form) {
        formListener = form;
    }

    /**
     * Rimuove il riferimento al modulo registrato
     */
    public static void clearFormListener() {
        formListener = null;
    }

    /**
     * Naviga alla pagina richiesta, chiedendo conferma
     * se il modulo attivo contiene modifiche non salvate.
     *
     * @param page pagina di destinazione
     */
    public static void navigate(Route page) {
        if (page == currentPage)
            return;
        if (formListener != null && formListener.hasPendingChanges()) {
            boolean confirmed = Window.confirm("Ci sono modifiche non salvate. Vuoi uscire senza salvarle?");
            if (!confirmed) return;
        }
        clearFormListener();
        currentPage = page;

        History.newItem(page.token(), false);
        mostraPagina(page);
    }

    /**
     * Verifica se una chiamata RPC è fallita perché
     * l'utente non è più autenticato.
     *
     * @param caught eccezione ricevuta dalla chiamata RPC
     * @return true se l'utente viene reindirizzato al login,
     * false se l'errore non riguarda l'autenticazione
     */
    public static boolean redirectIfSessionExpired(Throwable caught) {
        if (caught instanceof AuthException authException && authException.getError() == AuthError.NOT_AUTHENTICATED) {
            navigate(Route.LOGIN);
            return true;
        }
        return false;
    }

    private static void mostraPagina(Route pagina) {
        if (!pagina.requiresLogin()) {
            pagina.create(null).show();
            return;
        }
        AuthServiceAsync auth = GWT.create(AuthService.class);
        auth.currentUser(new AsyncCallback<>(){
            @Override
            public void onSuccess(Utente user){
                if (user == null)
                    showLogin();
                else
                    pagina.create(user).show();
            }
            @Override
            public void onFailure(Throwable caught){
                showLogin();
            }
        });
    }

    /**
     * Mostra il login al posto della pagina richiesta, allineando pagina corrente e token dell'URL:
     * dopo l'accesso, {@link #navigate(Route)} verso la pagina richiesta non viene scartata
     * perché già considerata corrente.
     */
    private static void showLogin() {
        currentPage = Route.LOGIN;
        History.replaceItem(Route.LOGIN.token(), false);
        Route.LOGIN.create(null).show();
    }
}
