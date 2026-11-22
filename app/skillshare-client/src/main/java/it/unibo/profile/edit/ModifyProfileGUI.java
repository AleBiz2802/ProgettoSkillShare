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
import it.unibo.profile.Utente;

/**
 * Gestisce la schermata di modifica del profilo.
 * <p>
 * * Recupera l'utente autenticato e visualizza il ProfileForm.
 * La gestione dei campi e il salvataggio sono delegati a {@link ProfileForm}.
 * </p>
 */
public class ModifyProfileGUI implements Page{

	private final AuthServiceAsync authService = GWT.create(AuthService.class);

	@Override
	public void show(){
		RootPanel.get().clear();
		Label resultMessage = new Label();

		// Pannello principale della pagina
		FlowPanel mainPanel = new FlowPanel();
		mainPanel.add(resultMessage);
		RootPanel.get().add(mainPanel);

		authService.currentUser(new AsyncCallback<>(){

			@Override
			public void onSuccess(Utente user){
				ProfileForm profileForm = new ProfileForm(user, "Modifica profilo", "Aggiorna le informazioni del tuo profilo", "Esci", Route.VIEW_PROFILE, Route.VIEW_PROFILE);
				mainPanel.add(profileForm);
			}

			@Override
			public void onFailure(Throwable caught){
				resultMessage.setText("Errore nel caricamento del profilo, riprova piu' tardi");
			}
		});
	}
}
