package it.unibo.layout;

import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.ui.*;
import it.unibo.profile.User;
import it.unibo.profile.UserBadge;

/**
 * Cornice delle pagine riservate agli utenti autenticati: un'intestazione e, sotto, l'area del contenuto.
 * <p>
 * L'intestazione ha a sinistra il logo, al centro l'area delle voci del menù e a destra l'avatar con lo username
 * dell'utente.
 * </p>
 * @implNote le classi {@code app-shell-*} sono definite in {@code layout.css}, iniettato dalla classe; la cornice si
 * crea a ogni pagina, così l'intestazione mostra sempre l'utente aggiornato
 * @implSpec Il contenuto di una pagina si inserisce con {@link #setWidget(IsWidget)}.
 */
public class AppShell extends Composite implements AcceptsOneWidget {
    private static final String LOGO_TEXT = "SkillShare Marketplace";
    private static final int AVATAR_SIZE = 40;

    static {
        StyleInjector.inject(LayoutResources.INSTANCE.css().getText());
    }

    private final SimplePanel content = new SimplePanel();

    /**
     * Crea la cornice per un utente.
     * @param user utente autenticato, mostrato nell'intestazione
     */
    public AppShell(User user) {
        Label logo = new Label(LOGO_TEXT);
        logo.setStyleName("app-shell-logo");

        FlowPanel menu = new FlowPanel();
        menu.setStyleName("app-shell-menu");

        UserBadge userBadge = new UserBadge(user.getUsername(), AVATAR_SIZE);
        userBadge.addStyleName("app-shell-user");

        FlowPanel header = new FlowPanel();
        header.setStyleName("app-shell-header");
        header.add(logo);
        header.add(menu);
        header.add(userBadge);

        FlowPanel shell = new FlowPanel();
        shell.add(header);
        shell.add(content);
        initWidget(shell);
    }

    /** Inserisce il contenuto di una pagina nell'area del contenuto, al posto di quello corrente. */
    @Override
    public void setWidget(IsWidget widget) {
        content.setWidget(widget);
    }
}
