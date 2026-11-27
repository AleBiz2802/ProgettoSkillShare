package it.unibo.profile;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;

import it.unibo.App;
import it.unibo.Page;
import it.unibo.Route;

public class HomeGUI implements Page{
	/** Servizio RPC usato per comunicare con il server */
	private final AuthServiceAsync authService = GWT.create(AuthService.class);

	@Override
	public void show(){
		RootPanel.get().clear();
		HTML title = new HTML("<h1>Benvenuto: </h1>");
		Button logoutButton = new Button("Esci");
		logoutButton.setVisible(false);

		Button myAdvsButton = new Button("I miei annunci");
		myAdvsButton.addClickHandler(event -> App.navigate(Route.MY_ADVS));
		myAdvsButton.setStyleName("btn");
		myAdvsButton.addStyleName("btn-primary");
		myAdvsButton.setVisible(false);

		Button advsExplorerButton = new Button("Cerca annunci");
		advsExplorerButton.setStyleName("btn");
		advsExplorerButton.addStyleName("btn-primary");
		advsExplorerButton.setVisible(false);
		advsExplorerButton.addClickHandler(event -> App.navigate(Route.ADVS_EXPLORER));

		ProfileAvatar profilePhoto = new ProfileAvatar();
		profilePhoto.addStyleName("profile-logo");
		profilePhoto.setAction("Vai al tuo profilo", () -> App.navigate(Route.VIEW_PROFILE));

		Label resultMessage = new Label();

		VerticalPanel mainPanel = new VerticalPanel();
		mainPanel.setSpacing(10);

		mainPanel.add(title);
		mainPanel.add(resultMessage);
		mainPanel.add(logoutButton);
		mainPanel.add(profilePhoto);
		mainPanel.add(myAdvsButton);
		mainPanel.add(advsExplorerButton);
		RootPanel.get().add(mainPanel);

		authService.currentUser(new AsyncCallback<>(){

			@Override
			public void onFailure(Throwable caught){
				if (App.redirectIfSessionExpired(caught)) return;
				if (caught instanceof AuthException authException){
					resultMessage.setText("Errore: " + authException.getError().getMessage());
				} else{
					resultMessage.setText("Si è verificato un errore, riprova più tardi");
				}
			}

			@Override
			public void onSuccess(User user){
				if (user == null){
					App.navigate(Route.LOGIN);
					return;
				}
				title.setHTML("<h1>Benvenuto: </h1>" + user.getEmail());
				logoutButton.setVisible(true);
				myAdvsButton.setVisible(true);
				advsExplorerButton.setVisible(true);
				profilePhoto.show(user);
			}
		});
		logoutButton.addClickHandler(event -> authService.logout(new AsyncCallback<>(){

			@Override
			public void onFailure(Throwable caught){
				if (App.redirectIfSessionExpired(caught)) return;

				if (caught instanceof AuthException authException)
					resultMessage.setText("Errore durante il logout: " + authException.getError().getMessage());
				else resultMessage.setText("Impossibile effettuare il logout, riprova più tardi");
			}

			@Override
			public void onSuccess(Void result){
				App.navigate(Route.LOGIN);
			}
		}));
	}
}
