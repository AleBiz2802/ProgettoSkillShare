package it.unibo.profile.edit;

import it.unibo.App;
import it.unibo.layout.AppShell;
import it.unibo.layout.Overlay;
import it.unibo.profile.User;
import it.unibo.routing.Route;

/**
 * Gestisce l'onboarding di primo accesso: la personalizzazione iniziale del profilo.
 * <p>
 * Non è una pagina: si apre come {@link Overlay} centrato e modale con il {@link ProfileForm} dell'utente, sopra la
 * pagina in cui è arrivato (vedi {@link App#navigate(Route, java.util.function.Consumer)}). La gestione dei
 * campi e il salvataggio sono delegati a {@link ProfileForm}.
 * </p>
 * <p>
 * "Salta" chiude il riquadro; con modifiche non salvate chiede prima la conferma di abbandono e, se l'utente annulla,
 * il riquadro resta con i valori inseriti. La conferma riuscita chiude il riquadro e mostra di nuovo la pagina
 * ({@link App#refresh()}), perché la cornice e la pagina leggano il profilo aggiornato.
 * </p>
 */
public class Onboarding {
    private final Overlay overlay;

    private Onboarding(User user) {
        ProfileForm profileForm = new ProfileForm(user, "Personalizza il profilo", "Aggiungi una biografia, una foto e i tuoi tag", "Salta", this::skip, this::complete);
        overlay = new Overlay(profileForm);
        overlay.addStyleName("onboarding-overlay"); // larghezza e margini del modulo: vedi profileform.css
    }

    /**
     * Apre il riquadro dell'onboarding sopra la pagina mostrata.
     * @param shell la cornice della pagina, che porta l'utente di cui si personalizza il profilo
     */
    public static void show(AppShell shell) {
        new Onboarding(shell.getUser()).overlay.showCentered();
    }

    /** Chiude il riquadro, se l'utente conferma l'abbandono delle eventuali modifiche non salvate. */
    private void skip() {
        if (App.dismissForm()) {
            overlay.hide();
        }
    }

    /** Chiude il riquadro e mostra di nuovo la pagina con il profilo aggiornato. */
    private void complete() {
        overlay.hide();
        App.refresh();
    }
}
