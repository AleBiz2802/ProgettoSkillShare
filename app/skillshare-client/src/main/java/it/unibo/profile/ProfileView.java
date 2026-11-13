package it.unibo.profile;

import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.VerticalPanel;
import it.unibo.skill.Tag;

import java.util.List;

public class ProfileView extends Composite{

    public ProfileView(Utente user){
        VerticalPanel panel = new VerticalPanel();

        ProfilePhoto photo = new ProfilePhoto();
        photo.show(user);

        Label username = new Label(user.getUsername());

        Label biography = new Label(user.getBio() == null || user.getBio().isBlank() ? "Nessuna bio" : user.getBio());

        List<Tag> tags = user.getTag();
        StringBuilder tagText = new StringBuilder();

        if (tags == null || tags.isEmpty()){
            tagText.append("Nessun tag di competenza");
        } else{
            for (Tag tag : tags){
                if (!tagText.isEmpty()){
                    tagText.append(", ");
                }
                tagText.append(tag.getName());
            }
        }
        Label tagLabel = new Label(tagText.toString());

        panel.add(photo);
        panel.add(username);
        panel.add(biography);
        panel.add(tagLabel);

        initWidget(panel);
    }
}
