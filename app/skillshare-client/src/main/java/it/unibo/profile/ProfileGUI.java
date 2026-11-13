package it.unibo.profile;


import com.google.gwt.user.client.ui.*;
import it.unibo.App;
import it.unibo.Page;
import it.unibo.Route;

public class ProfileGUI implements Page {

     private final Utente currentUser;

    public ProfileGUI(Utente currentUser) {
        this.currentUser = currentUser;
    }

    @Override
    public void show() {
        RootPanel.get().clear();

        VerticalPanel panel = new VerticalPanel();

        ProfileView profileView = new ProfileView(currentUser);

        Button editButton = new Button("Modifica profilo");

        editButton.addClickHandler(event -> App.navigate(Route.MODIFY_PROFILE));

        Button homeButton = new Button("Ritorna ad Home");

        homeButton.addClickHandler(event -> App.navigate(Route.HOME));

        panel.add(profileView);
        panel.add(editButton);
        panel.add(homeButton);

        RootPanel.get().add(panel);
    }
}
