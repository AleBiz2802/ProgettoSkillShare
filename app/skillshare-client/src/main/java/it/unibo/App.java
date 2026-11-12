package it.unibo;

import com.google.gwt.core.client.EntryPoint;
import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.History;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.Window;

import it.unibo.profile.*;

public class App implements EntryPoint {

    private static final String LOGIN_PAGE = "login";
    private static HasChanges formListener;
    private static String currentPage;


    @Override
    public void onModuleLoad() {

        // Gestisce il cambio di pagina tramite History
        History.addValueChangeHandler(event -> {

            String newPage = event.getValue();

            if (newPage.equals(currentPage)) {
                return;
            }

            if (formListener != null && formListener.hasPendingChanges()) {

                boolean confirmed = Window.confirm("Ci sono modifiche non salvate. Vuoi uscire senza salvarle?");

                if (!confirmed) {
                    History.newItem(currentPage, false);
                    return;
                }
            }

            clearFormListener();
            currentPage = newPage;
            mostraPagina(newPage);
        });


        // Avvisa l'utente se chiude o aggiorna la pagina con modifiche non salvate
        Window.addWindowClosingHandler(event -> {
            if (formListener != null && formListener.hasPendingChanges()) {
                event.setMessage("Ci sono modifiche non salvate. Vuoi uscire senza salvarle?");
            }
        });


        // Gestisce anche il refresh
        currentPage = History.getToken();
        mostraPagina(currentPage);
    }

    /**
     * Registra il modulo attualmente aperto
     *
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
    public static void navigate(String page) {

        if (page.equals(currentPage)) {
            return;
        }

        if (formListener != null && formListener.hasPendingChanges()) {

            boolean confirmed = Window.confirm("Ci sono modifiche non salvate. Vuoi uscire senza salvarle?");

            if (!confirmed) {
                return;
            }
        }

        clearFormListener();
        currentPage = page;

        History.newItem(page, false);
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
            navigate(LOGIN_PAGE);
            return true;
        }

        return false;
    }


    private static void mostraPagina(String pagina) {


        if ("login".equals(pagina)) {
            new LogInGUI().mostra();
            return;
        }

        AuthServiceAsync auth = GWT.create(AuthService.class);

        auth.currentUser(new AsyncCallback<Utente>() {

            @Override
            public void onSuccess(Utente user) {

                if (user == null) {
                    new LogInGUI().mostra();
                    return;
                }

                if ("personalize".equals(pagina)) {
                    new PersonalizeGUI().mostra();
                } else if ("modify-profile".equals(pagina)) {
                    new ModifyProfileGUI().mostra();
                } else if("view-profile".equals(pagina)){
                    new ProfileGUI(user).mostra();
                }
                 else {
                    new HomeGUI().mostra();
                }
            }

            @Override
            public void onFailure(Throwable caught) {
                new LogInGUI().mostra();
            }
        });
    }
}
