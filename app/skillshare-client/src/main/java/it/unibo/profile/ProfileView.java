package it.unibo.profile;

import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.safehtml.shared.SafeHtmlUtils;
import com.google.gwt.user.client.ui.*;
import it.unibo.author.AuthorProfile;
import it.unibo.form.FieldSection;
import it.unibo.skill.Tag;
import it.unibo.skill.TagChips;

import java.util.List;

/**
 * Dati del profilo di un utente: avatar, nome utente, biografia e tag di competenza.
 * @implNote le classi {@code profile-view-*} sono definite in {@code profileview.css}, iniettato dalla classe
 */
public class ProfileView extends Composite {
    static {
        StyleInjector.inject(ProfileViewResources.INSTANCE.css().getText());
    }

    private final FieldSection tagSection;

    public ProfileView(User user) {
        this(user.getUsername(), user.getBio(), user.getTag(), createAvatar(user));
    }

    public ProfileView(AuthorProfile author) {
        this(author.getUsername(), author.getBio(), author.getTag(), createAvatar(author));
    }

    private ProfileView(String username, String bio, List<Tag> tags, ProfileAvatar avatar) {
        avatar.addStyleName("profile-view-avatar");

        boolean hasBio = bio != null && !bio.isBlank();
        Label biography = new Label(hasBio ? bio : "Nessuna bio");
        biography.setStyleName("profile-view-bio");
        if (!hasBio) {
            biography.addStyleName("form-subtitle");
        }

        FlowPanel header = new FlowPanel();
        header.setStyleName("profile-view-header");
        header.add(avatar);
        header.add(new HTML("<h1>" + SafeHtmlUtils.htmlEscape(username) + "</h1>"));
        header.add(biography);

        Widget tagContent;
        if (tags == null || tags.isEmpty()) {
            Label noTags = new Label("Nessun tag di competenza");
            noTags.setStyleName("form-subtitle");
            tagContent = noTags;
        } else {
            tagContent = new TagChips(tags);
        }

        tagSection = new FieldSection("Tag", tagContent);
        FlowPanel panel = new FlowPanel();
        panel.add(header);
        panel.add(tagSection);
        initWidget(panel);
    }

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

    /**
     * Allinea la sezione dei tag, sia il titolo sia i tag; per default è a sinistra.
     * @param alignment {@link HasHorizontalAlignment#ALIGN_LEFT}, {@link HasHorizontalAlignment#ALIGN_CENTER} o
     *                  {@link HasHorizontalAlignment#ALIGN_RIGHT}
     */
    public void setTagAlignment(HasHorizontalAlignment.HorizontalAlignmentConstant alignment) {
        tagSection.setHorizontalAlignment(alignment);
    }
}
