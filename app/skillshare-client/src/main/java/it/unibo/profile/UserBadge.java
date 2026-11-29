package it.unibo.profile;

import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import it.unibo.control.Actionable;

/**
 * Identità di un utente: la sua foto profilo e, a fianco, lo username.
 * <p>Il badge non sa cosa aprire: chi lo usa gli assegna l'azione con {@link #setAction}.</p>
 * @implNote le classi {@code user-badge-*} sono definite in {@code userbadge.css}, iniettato dalla classe
 */
public class UserBadge extends Composite implements Actionable{
    static {
        StyleInjector.inject(UserBadgeResources.INSTANCE.css().getText());
    }

    private final FlowPanel panel = new FlowPanel();

    /**
     * Crea il badge di un utente.
     * @param username   username dell'utente, di cui si mostra la foto
     * @param avatarSize lato dell'avatar in pixel
     */
    public UserBadge(String username, int avatarSize){
        ProfileAvatar avatar = new ProfileAvatar(avatarSize);
        avatar.addStyleName("user-badge-avatar");
        avatar.show(username);

        Label name = new Label(username);
        name.setStyleName("user-badge-name");

        panel.setStyleName("user-badge");
        panel.add(avatar);
        panel.add(name);
        initWidget(panel);
    }
}
