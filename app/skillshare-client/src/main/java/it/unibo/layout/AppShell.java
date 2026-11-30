package it.unibo.layout;

import com.google.gwt.dom.client.Document;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.safehtml.shared.SafeHtmlUtils;
import com.google.gwt.user.client.ui.*;
import it.unibo.App;
import it.unibo.routing.Route;
import it.unibo.control.ActionLink;
import it.unibo.profile.ProfileView;
import it.unibo.profile.User;
import it.unibo.profile.UserBadge;

/**
 * Cornice delle pagine riservate agli utenti autenticati: un'intestazione e, sotto, l'area del contenuto.
 * <p>
 * L'intestazione ha a sinistra il logo (un collegamento alla <i>Pagina degli annunci</i>), al centro le voci del menù
 * (un collegamento per ogni {@link MenuItem}) e a destra l'avatar con lo username dell'utente. Se la finestra è stretta
 * le voci escono dall'intestazione e si aprono da un pulsante a sinistra del logo, in un riquadro sotto di esso. Avatar
 * e username aprono, sotto di essi, il riquadro del <i>profilo utente corrente</i>, con le azioni "Modifica profilo" e
 * "Logout".
 * </p>
 * <p>
 * La cornice occupa tutta l'altezza della finestra: l'intestazione resta ferma in alto e scorre solo l'area del
 * contenuto, con la sua barra di scorrimento.
 * </p>
 * @implNote le classi {@code app-shell-*} sono definite in {@code layout.css}, iniettato dalla classe; la cornice si
 * crea a ogni pagina, così l'intestazione e il riquadro del profilo mostrano sempre l'utente aggiornato
 * @implSpec Il contenuto di una pagina si inserisce con {@link #setWidget(IsWidget)}.
 */
public class AppShell extends Composite implements AcceptsOneWidget {
    private static final String LOGO_TEXT = "SkillShare Marketplace";
    private static final int AVATAR_SIZE = 40;
    private static final String BODY_STYLE = "app-shell-body";
    private static final String MENU_BUTTON_LABEL = "Menù";
    private static final String MENU_ITEMS_PROPERTY = "--menu-items";

    static {
        StyleInjector.inject(LayoutResources.INSTANCE.css().getText());
    }

    private final SimplePanel content = new SimplePanel();
    private final User user;
    private final UserBadge userBadge;
    private final FlowPanel header = new FlowPanel();
    private final ActionLink logo = new ActionLink(LOGO_TEXT, () -> App.navigate(Route.DEFAULT_ROUTE));
    /** Pulsante che apre il menù quando le voci non stanno nell'intestazione */
    private final Button menuButton = new Button();
    private Overlay profileOverlay;
    private Overlay menuOverlay;

    /**
     * Crea la cornice per un utente.
     * @param user utente autenticato, mostrato nell'intestazione
     */
    public AppShell(User user) {
        this.user = user;
        logo.addStyleName("app-shell-logo");
        menuButton.setStyleName("app-shell-hamburger");
        menuButton.setHTML(SafeHtmlUtils.fromSafeConstant(LayoutResources.INSTANCE.hamburgerIcon().getText()));
        menuButton.setTitle(MENU_BUTTON_LABEL);
        menuButton.addClickHandler(event -> toggleMenu());

        FlowPanel menu = new FlowPanel();
        menu.setStyleName("app-shell-menu");
        addMenuLinks(menu, () -> {
        });
        menu.getElement().setAttribute("style", MENU_ITEMS_PROPERTY + ": " + menu.getWidgetCount());

        userBadge = new UserBadge(user.getUsername(), AVATAR_SIZE);
        userBadge.addStyleName("app-shell-user");
        userBadge.setAction("Apri il tuo profilo", this::toggleProfile);

        header.setStyleName("app-shell-header");
        header.add(menuButton);
        header.add(logo);
        header.add(menu);
        header.add(userBadge);

        FlowPanel shell = new FlowPanel();
        shell.setStyleName("app-shell");
        shell.add(header);
        shell.add(content);
        content.setStyleName("app-shell-content");
        initWidget(shell);
    }

    /** @return l'utente autenticato mostrato nell'intestazione */
    public User getUser() {
        return user;
    }

    /**
     * Aggiunge a {@code panel} un collegamento per ogni voce del menù, nell'ordine di {@link MenuItem}.
     * @param beforeNavigation azione eseguita al clic, prima di aprire la pagina
     */
    private static void addMenuLinks(FlowPanel panel, Runnable beforeNavigation) {
        for (MenuItem item : MenuItem.values()) {
            panel.add(new ActionLink(item.getLabel(), () -> {
                beforeNavigation.run();
                App.navigate(item.getRoute());
            }));
        }
    }

    /**
     * Toglie il margine del {@code body} finché la cornice è agganciata, così l'intestazione arriva ai bordi della
     * finestra.
     */
    @Override
    protected void onLoad() {
        super.onLoad();
        Document.get().getBody().addClassName(BODY_STYLE);
    }

    /** Ripristina il margine del {@code body}, per le pagine senza cornice. */
    @Override
    protected void onUnload() {
        Document.get().getBody().removeClassName(BODY_STYLE);
        super.onUnload();
    }

    /** Apre il riquadro del menù se è chiuso, lo chiude se è aperto */
    private void toggleMenu() {
        if (menuOverlay != null && menuOverlay.isShowing()) {
            menuOverlay.hide();
        } else {
            openMenu();
        }
    }

    /** Apre il riquadro con le voci del menù */
    private void openMenu() {
        if (menuOverlay == null) {
            FlowPanel list = new FlowPanel();
            list.setStyleName("app-shell-menu-list");
            addMenuLinks(list, () -> menuOverlay.hide());
            menuOverlay = new Overlay(list);
            menuOverlay.addStyleName("app-shell-menu-overlay");
        }
        menuOverlay.showBelowAtLeftEdge(menuButton, header, logo);
    }

    /** Apre il riquadro del profilo se è chiuso, lo chiude se è aperto */
    private void toggleProfile() {
        if (profileOverlay != null && profileOverlay.isShowing()) {
            profileOverlay.hide();
        } else {
            openProfile();
        }
    }

    /**
     * Apre il riquadro del profilo, sotto il badge dell'utente e attaccato al bordo destro della pagina.
     * @implNote La cornice deve essere già agganciata alla pagina. <br> Il riquadro si posiziona rispetto al badge.
     */
    public void openProfile() {
        if (profileOverlay == null) {
            ProfileView profile = new ProfileView(user);
            profile.setTagAlignment(HasHorizontalAlignment.ALIGN_CENTER);
            profileOverlay = new Overlay(profile);
            profileOverlay.addAction("Modifica profilo", () -> App.navigate(Route.MODIFY_PROFILE))
                    .addStyleName("app-shell-profile-edit");
            profileOverlay.addAction("Logout", App::logout).addStyleName("app-shell-profile-logout");
        }
        profileOverlay.showBelowAtRightEdge(userBadge);
    }

    /** Inserisce il contenuto di una pagina nell'area del contenuto, al posto di quello corrente. */
    @Override
    public void setWidget(IsWidget widget) {
        content.setWidget(widget);
    }
}
