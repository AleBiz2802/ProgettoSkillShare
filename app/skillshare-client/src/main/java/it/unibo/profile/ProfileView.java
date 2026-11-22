package it.unibo.profile;

import com.google.gwt.safehtml.shared.SafeHtmlUtils;
import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.Widget;
import it.unibo.form.FieldSection;
import it.unibo.skill.Tag;
import it.unibo.skill.TagChips;

import java.util.List;

/**
 * Dati del profilo di un utente: avatar, nome utente, biografia e tag di competenza.
 * @implNote le classi {@code profile-view-*} sono definite in {@code profileview.css}, iniettato da {@link ProfileGUI}
 */
public class ProfileView extends Composite{

    public ProfileView(Utente user){
        ProfileAvatar avatar = new ProfileAvatar();
        avatar.addStyleName("profile-view-avatar");
        avatar.show(user);

        boolean hasBio = user.getBio() != null && !user.getBio().isBlank();
        Label biography = new Label(hasBio ? user.getBio() : "Nessuna bio");
        biography.setStyleName("profile-view-bio");
        if (!hasBio) biography.addStyleName("form-subtitle");

        FlowPanel header = new FlowPanel();
        header.setStyleName("profile-view-header");
        header.add(avatar);
        header.add(new HTML("<h1>" + SafeHtmlUtils.htmlEscape(user.getUsername()) + "</h1>"));
        header.add(biography);

        List<Tag> tags = user.getTag();
        Widget tagContent;
        if (tags == null || tags.isEmpty()){
            Label noTags = new Label("Nessun tag di competenza");
            noTags.setStyleName("form-subtitle");
            tagContent = noTags;
        } else tagContent = new TagChips(tags);

        FlowPanel panel = new FlowPanel();
        panel.add(header);
        panel.add(new FieldSection("Tag", tagContent));

        initWidget(panel);
    }
}
