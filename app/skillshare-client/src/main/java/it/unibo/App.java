package it.unibo;

import com.google.gwt.core.client.EntryPoint;
import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import it.unibo.profile.*;

/** Entry point dell'applicazione */
public class App implements EntryPoint {
	private final AuthServiceAsync authService = GWT.create(AuthService.class);
	/** Metodo chiamato all'avvio dell'applicazione */
	@Override
	public void onModuleLoad() {
		AuthServiceAsync auth = GWT.create(AuthService.class);

		auth.currentUser(new AsyncCallback<Utente>() {
			@Override
			public void onSuccess(Utente utente) {
				if (utente == null) {
					// nessuna sessione: mostra registrazione/login
					new  LogInGUI().mostra();
				} else {
					// utente già loggato: mostra la schermata che c'era dopo il login
					new HomeGUI().mostra();
				}
			}

			@Override
			public void onFailure(Throwable caught) {
				new LogInGUI().mostra();
			}
		});
	}
}