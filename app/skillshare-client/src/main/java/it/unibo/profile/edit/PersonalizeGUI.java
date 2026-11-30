package it.unibo.profile.edit;

import com.google.gwt.user.client.ui.AcceptsOneWidget;
import it.unibo.App;
import it.unibo.Page;
import it.unibo.Route;
import it.unibo.adv.AdvertsGUI;
import it.unibo.layout.Overlay;
import it.unibo.profile.User;

/**
 * Gestisce l'onboarding di primo accesso: la personalizzazione iniziale del profilo.
 * <p>
 * Nel contenitore mostra la <i>Pagina degli annunci</i>; sopra di essa apre un {@link Overlay} centrato e modale con il
 * {@link ProfileForm} dell'utente ricevuto dalla rotta. La gestione dei campi e il salvataggio sono delegati a
 * {@link ProfileForm}.
 * </p>
 * <p>
 * "Salta" e la conferma riuscita portano alla <i>Pagina degli annunci</i>, che chiude il riquadro. Con modifiche non
 * salvate "Salta" chiede la conferma di abbandono: se l'utente annulla, il riquadro resta con i valori inseriti.
 * </p>
 */
public class PersonalizeGUI implements Page {
    private final User user;

    /**
     * Costruisce la schermata.
     * @param user utente autenticato, di cui si personalizza il profilo
     */
    public PersonalizeGUI(User user) {
        this.user = user;
    }

    @Override
    public void show(AcceptsOneWidget container) {
        new AdvertsGUI(user).show(container);
        ProfileForm profileForm = new ProfileForm(user, "Personalizza il profilo", "Aggiungi una biografia, una foto e i tuoi tag", "Salta", () -> App.navigate(Route.ADVERTS), () -> App.navigate(Route.ADVERTS));
        new Overlay(profileForm).showCentered();
    }
}
