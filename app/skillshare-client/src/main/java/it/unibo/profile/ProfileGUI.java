package it.unibo.profile;


import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.ui.*;
import it.unibo.App;
import it.unibo.Page;
import it.unibo.Route;

public class ProfileGUI implements Page {
    static {
        StyleInjector.inject(ProfileViewResources.INSTANCE.css().getText());
    }
	private final Utente currentUser;

    public ProfileGUI(Utente currentUser) {
        this.currentUser = currentUser;
    }

    @Override
    public void show() {
        RootPanel.get().clear();

        FlowPanel panel = new FlowPanel();
        panel.setStyleName("form");
        panel.addStyleName("form-page");

        ProfileView profileView = new ProfileView(currentUser);

        Button homeButton = new Button("Ritorna alla Home");
        homeButton.setStyleName("btn");
        homeButton.addStyleName("profile-view-back");
        homeButton.addClickHandler(event -> App.navigate(Route.HOME));

        Button editButton = new Button("Modifica profilo");
        editButton.setStyleName("btn");
        editButton.addStyleName("btn-primary");
        editButton.addClickHandler(event -> App.navigate(Route.MODIFY_PROFILE));

        FlowPanel actions = new FlowPanel();
        actions.setStyleName("form-actions");
        actions.add(homeButton);
        actions.add(editButton);

        panel.add(profileView);
        panel.add(actions);

        RootPanel.get().add(panel);
    }
}
