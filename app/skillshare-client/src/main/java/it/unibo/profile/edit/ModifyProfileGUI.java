package it.unibo.profile.edit;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.RootPanel;
import it.unibo.Page;
import it.unibo.Route;
import it.unibo.profile.AuthService;
import it.unibo.profile.AuthServiceAsync;
import it.unibo.profile.User;

/**
 * Gestisce la schermata di modifica del profilo.
 * <p>
 * * Recupera l'utente autenticato e visualizza il ProfileForm.
 * La gestione dei campi e il salvataggio sono delegati a {@link ProfileForm}.
 * </p>
 * <p>
 * Il token della rotta può indicare il campo su cui portare il focus, ad esempio {@code modify-profile/tags}.
 * </p>
 */
public class ModifyProfileGUI implements Page{
	/** Parametro della rotta che porta il focus sul campo dei tag. */
	public static final String FOCUS_TAGS = "tags";

	private final AuthServiceAsync authService = GWT.create(AuthService.class);
	private final String focus;

	/**
	 * Costruisce la schermata.
	 * @param focus campo su cui portare il focus, ad esempio {@link #FOCUS_TAGS}; <br> {@code null} o un valore
	 *              sconosciuto lasciano il focus dov'è
	 */
	public ModifyProfileGUI(String focus){
		this.focus = focus;
	}

	@Override
	public void show(){
		RootPanel.get().clear();
		Label resultMessage = new Label();

		// Pannello principale della pagina
		FlowPanel mainPanel = new FlowPanel();
		mainPanel.setStyleName("form-page"); // a tutta larghezza, per l'ingresso dei riquadri
		mainPanel.add(resultMessage);
		RootPanel.get().add(mainPanel);

		authService.currentUser(new AsyncCallback<>(){

			@Override
			public void onSuccess(User user){
				ProfileForm profileForm = new ProfileForm(user, "Modifica profilo", "Aggiorna le informazioni del tuo profilo", "Esci", Route.VIEW_PROFILE, Route.VIEW_PROFILE);
				mainPanel.add(profileForm);
				if (FOCUS_TAGS.equals(focus)) profileForm.focusTags();
			}

			@Override
			public void onFailure(Throwable caught){
				resultMessage.setText("Errore nel caricamento del profilo, riprova piu' tardi");
			}
		});
	}
}
