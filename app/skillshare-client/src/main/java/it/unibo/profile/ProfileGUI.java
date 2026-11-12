package it.unibo.profile;


import com.google.gwt.user.client.ui.*;
import it.unibo.App;

public class ProfileGUI{

     private final Utente currentUser;

    public ProfileGUI(Utente currentUser) {
        this.currentUser = currentUser;
    }

    public void mostra(){
        RootPanel.get().clear();

        VerticalPanel panel = new VerticalPanel();

        ProfileView profileView = new ProfileView(currentUser);

        Button editButton = new Button("Modifica profilo");

        editButton.addClickHandler(event -> {
            App.navigate("modify-profile");
        });

        Button homeButton = new Button("Ritorna ad Home");

        homeButton.addClickHandler(event -> {
            App.navigate("home");
        });

        panel.add(profileView);
        panel.add(editButton);
        panel.add(homeButton);

        RootPanel.get().add(panel);
    }  
}
