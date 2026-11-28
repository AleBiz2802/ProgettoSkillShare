package it.unibo.profile;

import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.safehtml.shared.SafeHtmlUtils;
import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.Widget;

import it.unibo.author.AuthorProfile;
import it.unibo.form.FieldSection;
import it.unibo.skill.Tag;
import it.unibo.skill.TagChips;

import java.util.List;

/**
 * Dati del profilo di un utente: avatar, nome utente, biografia e tag di competenza.
 * @implNote le classi {@code profile-view-*} sono definite in {@code profileview.css}, iniettato da {@link ProfileGUI}
 */
public class ProfileView extends Composite{

    private static ProfileAvatar createAvatar(User user) {
        ProfileAvatar avatar = new ProfileAvatar();
        avatar.show(user);
        return avatar;
    }

    private static ProfileAvatar createAvatar(AuthorProfile author) {
        ProfileAvatar avatar = new ProfileAvatar();
        avatar.showAuthorPhoto(author);
        return avatar;
    }
    static {
        StyleInjector.inject(ProfileViewResources.INSTANCE.css().getText());
    }

    public ProfileView(User user) {
        this(user.getUsername(),user.getBio(),user.getTag(), createAvatar(user));
    }

    public ProfileView(AuthorProfile author) {
        this(author.getUsername(),author.getBio(),author.getTag(),createAvatar(author));
    }

    private ProfileView(String username,String bio,List<Tag> tags,ProfileAvatar avatar){
        avatar.addStyleName("profile-view-avatar");

        boolean hasBio = bio != null && !bio.isBlank();
        Label biography = new Label(hasBio ? bio : "Nessuna bio");
        biography.setStyleName("profile-view-bio");
        if (!hasBio) biography.addStyleName("form-subtitle");

        FlowPanel header = new FlowPanel();
        header.setStyleName("profile-view-header");
        header.add(avatar);
        header.add(new HTML("<h1>" + SafeHtmlUtils.htmlEscape(username) + "</h1>"));
        header.add(biography);

        Widget tagContent;
        if (tags == null || tags.isEmpty()){
            Label noTags = new Label("Nessun tag di competenza");
            noTags.setStyleName("form-subtitle");
            tagContent = noTags;
        }
        else tagContent = new TagChips(tags);

        FlowPanel panel = new FlowPanel();
        panel.add(header);
        panel.add(new FieldSection("Tag", tagContent));

        initWidget(panel);
    }
}
