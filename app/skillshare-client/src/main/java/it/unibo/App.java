
package it.unibo;

import com.google.gwt.core.client.EntryPoint;
import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.History;
import com.google.gwt.user.client.rpc.AsyncCallback;

import it.unibo.profile.*;

public class App implements EntryPoint {

    private final AuthServiceAsync authService =
        GWT.create(AuthService.class);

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

    private static void mostraPagina(String pagina) {

        AuthServiceAsync auth =
            GWT.create(AuthService.class);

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
