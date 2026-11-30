package it.unibo.profile.edit;

import com.google.gwt.user.client.ui.AcceptsOneWidget;
import it.unibo.App;
import it.unibo.routing.Page;
import it.unibo.layout.AppShell;
import it.unibo.profile.User;

/**
 * Gestisce la schermata di modifica del profilo.
 * <p>
 * Mostra il {@link ProfileForm} dell'utente ricevuto dalla rotta; la gestione dei campi e il salvataggio sono delegati
 * a {@link ProfileForm}.
 * </p>
 * <p>
 * "Esci" e la conferma riuscita riportano alla pagina da cui è stata aperta ({@link App#navigateBack()}); dopo la
 * conferma si riapre anche il riquadro del profilo ({@link AppShell#openProfile()}), con i dati aggiornati.
 * </p>
 * <p>
 * Il token della rotta può indicare il campo su cui portare il focus, ad esempio {@code modify-profile/tags}.
 * </p>
 */
public class ModifyProfileGUI implements Page {
    /** Parametro della rotta che porta il focus sul campo dei tag. */
    public static final String FOCUS_TAGS = "tags";
    private final User user;
    private final String focus;

    /**
     * Costruisce la schermata.
     * @param user  utente autenticato, di cui si modifica il profilo
     * @param focus campo su cui portare il focus, ad esempio {@link #FOCUS_TAGS}; <br> {@code null} o un valore
     *              sconosciuto lasciano il focus dov'è
     */
    public ModifyProfileGUI(User user, String focus) {
        this.user = user;
        this.focus = focus;
    }

    @Override
    public void show(AcceptsOneWidget container) {
        ProfileForm profileForm = new ProfileForm(user, "Modifica profilo", "Aggiorna le informazioni del tuo profilo", "Esci", App::navigateBack, () -> App.navigateBack(AppShell::openProfile));
        container.setWidget(profileForm);
        if (FOCUS_TAGS.equals(focus)) {
            profileForm.focusTags();
        }
    }
}
