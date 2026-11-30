package it.unibo.layout;

import com.google.gwt.dom.client.Document;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.ui.*;
import it.unibo.App;
import it.unibo.Route;
import it.unibo.profile.ProfileView;
import it.unibo.profile.User;
import it.unibo.profile.UserBadge;

/**
 * Cornice delle pagine riservate agli utenti autenticati: un'intestazione e, sotto, l'area del contenuto.
 * <p>
 * L'intestazione ha a sinistra il logo, al centro l'area delle voci del menù e a destra l'avatar con lo username
 * dell'utente. Avatar e username aprono, sotto di essi, il riquadro del <i>profilo utente corrente</i>, con le azioni
 * "Modifica profilo" e "Logout".
 * </p>
 * @implNote le classi {@code app-shell-*} sono definite in {@code layout.css}, iniettato dalla classe; la cornice si
 * crea a ogni pagina, così l'intestazione e il riquadro del profilo mostrano sempre l'utente aggiornato
 * @implSpec Il contenuto di una pagina si inserisce con {@link #setWidget(IsWidget)}.
 */
public class AppShell extends Composite implements AcceptsOneWidget {
    private static final String LOGO_TEXT = "SkillShare Marketplace";
    private static final int AVATAR_SIZE = 40;
    private static final String BODY_STYLE = "app-shell-body";

    static {
        StyleInjector.inject(LayoutResources.INSTANCE.css().getText());
    }

    private final SimplePanel content = new SimplePanel();
    private final User user;
    private final UserBadge userBadge;
    /** Riquadro del profilo, creato alla prima apertura */
    private Overlay profileOverlay;

    /**
     * Crea la cornice per un utente.
     * @param user utente autenticato, mostrato nell'intestazione
     */
    public AppShell(User user) {
        this.user = user;
        Label logo = new Label(LOGO_TEXT);
        logo.setStyleName("app-shell-logo");

        FlowPanel menu = new FlowPanel();
        menu.setStyleName("app-shell-menu");

        userBadge = new UserBadge(user.getUsername(), AVATAR_SIZE);
        userBadge.addStyleName("app-shell-user");
        userBadge.setAction("Apri il tuo profilo", this::toggleProfile);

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

    /** Apre il riquadro del profilo se è chiuso, lo chiude se è aperto: un secondo clic sul badge lo richiude. */
    private void toggleProfile() {
        if (profileOverlay != null && profileOverlay.isShowing()) {
            profileOverlay.hide();
        } else {
            openProfile();
        }
    }

    /**
     * Apre il riquadro del profilo, sotto il badge dell'utente e attaccato al bordo destro della pagina.
     * @implNote La cornice deve essere già agganciata alla pagina: il riquadro si posiziona rispetto al badge.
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
