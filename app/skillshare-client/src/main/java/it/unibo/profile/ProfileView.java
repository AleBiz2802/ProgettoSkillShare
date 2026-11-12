package it.unibo.profile;

import java.util.List;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.ui.*;

import it.unibo.skill.Tag;


    public class ProfileView extends Composite {

        public ProfileView(Utente user) {
            VerticalPanel panel = new VerticalPanel();

            Image photo = new Image();
            photo.setUrl(user.getFoto().isBlank()? GWT.getHostPageBaseURL()+ "images/profile-picture-default.jpg" :user.getFoto());
            photo.setPixelSize(80, 80);

            Label username = new Label(user.getUsername());

            Label biography = new Label(user.getBio() == null || user.getBio().isBlank()? "Nessuna bio": user.getBio());

            List<Tag> tags = user.getTag();
            StringBuilder tagText = new StringBuilder();

            if (tags == null || tags.isEmpty()) {
                tagText.append("Nessun tag di competenza");
            }
            else {
                for (Tag tag : tags) {
                    if (tagText.length() > 0) {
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
    

