package it.unibo;

import java.util.function.Function;

import it.unibo.adv.NewAdvGUI;
import it.unibo.adv.MyAdvsGUI;
import it.unibo.profile.HomeGUI;
import it.unibo.profile.LogInGUI;
import it.unibo.profile.ProfileGUI;
import it.unibo.profile.Utente;
import it.unibo.profile.edit.ModifyProfileGUI;
import it.unibo.profile.edit.PersonalizeGUI;

/**
 * Pagine raggiungibili dell'applicazione, ciascuna con la factory della propria schermata.
 * Il token nell'URL è il nome della costante, in minuscolo con i trattini
 * al posto dei {@code _} (es. {@code MODIFY_PROFILE -> modify-profile}).
 */
public enum Route {
    HOME(user -> new HomeGUI()),
    LOGIN(user -> new LogInGUI(), false),
    PERSONALIZE(user -> new PersonalizeGUI()),
    MODIFY_PROFILE(user -> new ModifyProfileGUI()),
    NEW_ADV(NewAdvGUI::new),
    MY_ADVS(MyAdvsGUI::new),
    VIEW_PROFILE(ProfileGUI::new);

    private final Function<Utente, Page> factory;
    private final boolean requiresLogin;

    Route(Function<Utente, Page> factory) {
        this(factory, true);
    }

    Route(Function<Utente, Page> factory, boolean requiresLogin) {
        this.factory = factory;
        this.requiresLogin = requiresLogin;
    }

    /**@return true se la pagina è accessibile solo da utenti autenticati */
    public boolean requiresLogin() {
        return requiresLogin;
    }

    /**
     * Crea la schermata associata alla rotta.
     *
     * @param user utente autenticato, oppure {@code null} per le rotte che non richiedono il login
     * @return la schermata da mostrare
     */
    public Page create(Utente user) {
        return factory.apply(user);
    }

    /**@return il token da usare nell'URL */
    public String token() {
        return name().toLowerCase().replace('_', '-');
    }

    /**
     * Converte il token dell'URL nella rotta corrispondente.
     * @param token token dell'URL
     * @return la rotta corrispondente, oppure {@code HOME} se il token è vuoto o sconosciuto
     */
    public static Route fromToken(String token) {
        try {
            return valueOf(token.toUpperCase().replace('-', '_'));
        } catch (IllegalArgumentException e) {
            return HOME;
        }
    }
}
