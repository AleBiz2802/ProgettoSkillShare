
package it.unibo;

import com.google.gwt.core.client.EntryPoint;
import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.History;
import com.google.gwt.user.client.rpc.AsyncCallback;

import it.unibo.profile.*;

public class App implements EntryPoint {

    private static final String LOGIN_PAGE = "login";

    @Override
    public void onModuleLoad() {

        // Gestisce il cambio di pagina
        History.addValueChangeHandler(event -> {
            mostraPagina(event.getValue());
        });

        // Gestisce anche il refresh
        mostraPagina(History.getToken());
    }

    public static void navigate(String pagina) {
        History.newItem(pagina, false);
        mostraPagina(pagina);
    }


    /**
     * Verifica se una chiamata RPC è fallita perché
     * l'utente non è più autenticato.
     *
     * @param caught eccezione ricevuta dalla chiamata RPC
     * @return true se l'utente viene reindirizzato al login,
     *         false se l'errore non riguarda l'autenticazione
     */
    public static boolean redirectIfSessionExpired(Throwable caught) {
        if (caught instanceof AuthException authException
                && authException.getError() == AuthError.NOT_AUTHENTICATED) {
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
                } 
                else if ("modify-profile".equals(pagina)) {
                    new ModifyProfileGUI().mostra();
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
