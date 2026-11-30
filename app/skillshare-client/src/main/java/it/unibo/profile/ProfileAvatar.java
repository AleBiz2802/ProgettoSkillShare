package it.unibo.profile;

import com.google.gwt.core.client.GWT;
import com.google.gwt.http.client.URL;
import com.google.gwt.user.client.ui.Image;
import it.unibo.control.Actionable;

import it.unibo.author.AuthorProfile;

/**
 * Foto profilo dell'utente connesso, con segnaposto se manca o non si carica.
 * @implNote la foto è servita da {@code PhotoUploadServlet} (GET) e riguarda solo l'utente connesso
 */
public class ProfileAvatar extends Image implements Actionable{
	private static final int DEFAULT_SIZE = 80;

	/** Crea l'avatar di 80 px, con il segnaposto. */
	public ProfileAvatar(){
		this(DEFAULT_SIZE);
	}

	/**
	 * Crea l'avatar quadrato, con il segnaposto.
	 * @param size lato in pixel
	 */
	public ProfileAvatar(int size){
		String placeholder = GWT.getHostPageBaseURL() + "images/profile-picture-default.jpg";

		setUrl(placeholder);
		setPixelSize(size, size);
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
	 * Mostra la foto dell'utente con lo username dato, o il segnaposto se non ne ha una o non si carica.
	 * @param username username di un utente, non {@code null}
	 */
	public void show(String username){
		setUrl(GWT.getModuleBaseURL() + "upload-photo?username=" + URL.encodeQueryString(username));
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
