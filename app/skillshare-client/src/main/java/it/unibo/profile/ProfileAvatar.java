package it.unibo.profile;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.Style;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.event.dom.client.KeyDownEvent;
import com.google.gwt.http.client.URL;
import com.google.gwt.user.client.ui.Image;

import it.unibo.author.AuthorProfile;

/**
 * Foto profilo dell'utente connesso, con segnaposto se manca o non si carica.
 * @implNote la foto è servita da {@code PhotoUploadServlet} (GET) e riguarda solo l'utente connesso
 */
public class ProfileAvatar extends Image{
	private static final int SIZE = 80;

	public ProfileAvatar(){
		String placeholder = GWT.getHostPageBaseURL() + "images/profile-picture-default.jpg";

		setUrl(placeholder);
		setPixelSize(SIZE, SIZE);
		addErrorHandler(event -> {
			if (!placeholder.equals(getUrl())){
				setUrl(placeholder);
			}
		});
	}

	/**
	 * Mostra la foto dell'utente, o il segnaposto se non ne ha una.
	 * @param user utente connesso
	 */
	public void show(User user){
		if (user.getPhoto() != null && !user.getPhoto().isBlank()){
			setUrl(GWT.getModuleBaseURL() + "upload-photo");
		}
	}

	/**
	 * Rende la foto un controllo:
	 * <p>
	 * raggiungibile con {@code Tab} e si attiva con il <i>clic</i>, con {@code Invio} e con la <i>barra spaziatrice</i>.
	 * </p>
	 * @param label  descrizione dell'azione, mostrata come suggerimento e letta dagli assistenti vocali
	 * @param action azione eseguita all'attivazione
	 */
	public void setAction(String label, Runnable action){
		getElement().setTabIndex(0);
		getElement().setAttribute("role", "button");
		getElement().setAttribute("aria-label", label);
		setTitle(label);
		getElement().getStyle().setCursor(Style.Cursor.POINTER);
		addClickHandler(event -> action.run());
		addDomHandler(event -> {
			int key = event.getNativeKeyCode();
			if (key == KeyCodes.KEY_ENTER || key == KeyCodes.KEY_SPACE){
				event.preventDefault();
				action.run();
			}
		}, KeyDownEvent.getType());
	}

	/**
	 * Mostra la foto del profilo pubblico dell'autore.
	 */
	public void showAuthorPhoto(AuthorProfile author) {
		if (Boolean.TRUE.equals(author.getHasPhoto())) {
			setUrl(GWT.getModuleBaseURL()+ "upload-photo?username="+ URL.encodeQueryString(author.getUsername()));
		}
		else {
			setUrl(GWT.getHostPageBaseURL()+ "images/profile-picture-default.jpg");
		}
	}
}
