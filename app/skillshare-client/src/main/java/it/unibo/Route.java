package it.unibo;

import java.util.function.Function;

import com.google.gwt.http.client.URL;
import it.unibo.adv.AdvsExplorerGUI;
import it.unibo.adv.ModifyAdvGUI;
import it.unibo.adv.NewAdvGUI;
import it.unibo.adv.MyAdvsGUI;
import it.unibo.profile.HomeGUI;
import it.unibo.profile.LogInGUI;
import it.unibo.profile.ProfileGUI;
import it.unibo.profile.User;
import it.unibo.profile.edit.ModifyProfileGUI;
import it.unibo.profile.edit.PersonalizeGUI;

/**
 * Pagine raggiungibili dell'applicazione.
 */
public enum Route {
    HOME(user -> new HomeGUI()),
    LOGIN(user -> new LogInGUI(), false),
    PERSONALIZE(user -> new PersonalizeGUI()),
    MODIFY_PROFILE(user -> new ModifyProfileGUI()),
    NEW_ADV(NewAdvGUI::new),
    MODIFY_ADV(user -> new ModifyAdvGUI(user, null)),
    MY_ADVS(MyAdvsGUI::new),
    ADVS_EXPLORER(AdvsExplorerGUI::new),
    VIEW_PROFILE(ProfileGUI::new);

    private final Function<User, Page> factory;
    private final boolean requiresLogin;
    private static final String SEPARATOR = "/";

    Route(Function<User, Page> factory) {
        this(factory, true);
    }

    Route(Function<User, Page> factory, boolean requiresLogin) {
        this.factory = factory;
        this.requiresLogin = requiresLogin;
    }

    public boolean requiresLogin() {
        return requiresLogin;
    }

    /** Crea una pagina senza parametri aggiuntivi. */
    public Page create(User user) {
        return factory.apply(user);
    }

    /** Crea una pagina utilizzando il token completo. */
    public Page create(User user, String fullToken) {
        if (this == MODIFY_ADV) {
            return new ModifyAdvGUI(user, advertIdFromToken(fullToken));
        }
        return create(user);
    }

    /**
     * Restituisce il token della pagina.
     */
    public String token() {
        return name().toLowerCase().replace('_', '-');
    }

    /** Costruisce il token per la modifica di un annuncio. */
    public String token(String advertId) {
        if (this != MODIFY_ADV) {
            throw new IllegalStateException("Questa rotta non accetta un ID annuncio");
        }
        if (advertId == null || advertId.trim().isEmpty()) {
            throw new IllegalArgumentException("ID annuncio mancante");
        }
        return token() + SEPARATOR + URL.encodeQueryString(advertId);
    }

    /** Estrae l'ID dell'annuncio dal token. */
    public static String advertIdFromToken(String fullToken) {
        String prefix = MODIFY_ADV.token() + SEPARATOR;
        if (fullToken == null || !fullToken.startsWith(prefix)) {
            return null;
        }
        String id = decodeAdvertId(fullToken.substring(prefix.length()));
        if (id == null || id.trim().isEmpty() || id.contains(SEPARATOR)) {
            return null;
        }
        return id;
    }

    /** Decodifica l'ID dell'annuncio gestendo eventuali errori JavaScript */
    private static native String decodeAdvertId(String encodedId) /*-{
    try {
        return $wnd.decodeURIComponent(
            encodedId.replace(/\+/g, "%20")
        );
    } catch (error) {
        if (error instanceof $wnd.URIError) {
            return null;
        }
        throw error;
    }

    }-*/;

    /** Converte il token dell'URL nella rotta corrispondente. */
    public static Route fromToken(String token) {
        if (token == null || token.isEmpty()) {
            return HOME;
        }
        if (token.equals(MODIFY_ADV.token()) || token.startsWith(MODIFY_ADV.token() + SEPARATOR)) {
            return MODIFY_ADV;
        }
        try {
            return valueOf(token.toUpperCase().replace('-', '_'));
        } catch (IllegalArgumentException e) {
            return HOME;
        }
    }
}
