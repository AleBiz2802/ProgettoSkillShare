package it.unibo;

import com.google.gwt.core.client.EntryPoint;
import it.unibo.profile.RegistrationGui;

/** Entry point dell'applicazione */
public class App implements EntryPoint {

	/** Metodo chiamato all'avvio dell'applicazione */
	@Override
	public void onModuleLoad() {
		new RegistrationGui().mostra();
	}
}