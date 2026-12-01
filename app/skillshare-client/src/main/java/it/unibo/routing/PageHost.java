package it.unibo.routing;

import com.google.gwt.user.client.ui.AcceptsOneWidget;
import com.google.gwt.user.client.ui.RootPanel;

import it.unibo.layout.AppShell;
import it.unibo.profile.User;

import java.util.function.Consumer;

/**
 * Mostra le pagine nel documento:
 * <p> Le rotte riservate agli utenti autenticati nell'area del contenuto di una nuova
 * {@link AppShell}, le altre direttamente nel {@code ROOT_DOCUMENT} </p>
 * @implNote Pulisce {@link RootPanel} prima di mostrare la nuova pagina e chiude gli eventuali {@code Overlay} aperti.
 * La pagina precedente resta visibile finché la nuova non è pronta.
 */
public final class PageHost {
    /** Contenitore delle pagine senza shell */
    private static final AcceptsOneWidget ROOT_DOCUMENT = widget -> RootPanel.get().add(widget);

    private PageHost() {
    }

    /**
     * Mostra la pagina a cui porta il token.
     * @param page      rotta del token
     * @param token     token completo, da cui la pagina ricava l'eventuale parametro
     * @param user      utente autenticato; ignorato dalle rotte t.c. {@link Route#requiresLogin()} {@code == false}
     * @param afterShow azione da eseguire sulla shell dopo aver mostrato la pagina, o {@code null} (ignorata dalle
     *                  pagine senza shell)
     * @return {@code false} se la rotta richiede il login e {@code user} è {@code null}: non viene mostrato nulla e
     * resta la pagina precedente
     */
    static boolean show(Route page, String token, User user, Consumer<AppShell> afterShow) {
        if (!page.requiresLogin()) {
            RootPanel.get().clear();
            page.create(null, token).show(ROOT_DOCUMENT);
            return true;
        } // Se la pagina richiede il login
        if (user == null) {
            return false;
        }
        RootPanel.get().clear();
        AppShell shell = new AppShell(user);
        RootPanel.get().add(shell);
        page.create(user, token).show(shell);
        if (afterShow != null) {
            afterShow.accept(shell);
        }
        return true;
    }
}
