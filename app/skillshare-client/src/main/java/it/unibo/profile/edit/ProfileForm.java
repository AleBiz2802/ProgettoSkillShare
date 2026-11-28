package it.unibo.profile.edit;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.InputElement;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.safehtml.shared.SafeHtmlUtils;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;
import it.unibo.App;
import it.unibo.HasChanges;
import it.unibo.Route;
import it.unibo.notice.ErrorBox;
import it.unibo.form.ErrorList;
import it.unibo.form.FieldSection;
import it.unibo.form.FormErrors;
import it.unibo.notice.InlineNotice;
import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import it.unibo.profile.PersonalizationService;
import it.unibo.profile.PersonalizationServiceAsync;
import it.unibo.profile.PhotoFormat;
import it.unibo.profile.PhotoUpload;
import it.unibo.profile.ProfileError;
import it.unibo.profile.ProfileException;
import it.unibo.profile.ProfileAvatar;
import it.unibo.profile.ProfileValidator;
import it.unibo.profile.User;
import it.unibo.skill.Tag;
import it.unibo.skill.TagError;
import it.unibo.skill.TagException;
import it.unibo.skill.TagSection;
import it.unibo.skill.TagValidator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Componente riutilizzabile per la personalizzazione e la modifica del profilo utente.
 * Classe che si occupa di creare il form, apprendere le dati e verifica i cambiamenti
 * (tramite {@link ProfileValidator},{@link TagValidator})
 * <p>
 * Implementa {@link HasChanges} per rilevare le modifiche non salvate
 * </p>
 * @implNote La foto viene inviata tramite PhotoUploadServlet,
 * mentre la biografia e le competenze vengono aggiornate
 * attraverso il servizio di personalizzazione.
 */
public class ProfileForm extends Composite implements HasChanges{
	static{
		StyleInjector.inject(ProfileFormResources.INSTANCE.css().getText());
	}
	private final User user;
	private final Route successRoute;
	private final PersonalizationServiceAsync personalizationService = GWT.create(PersonalizationService.class);
	private TextArea bioField;
	private FieldSection bioSection;
	private FileUpload photoUpload;
	private Button removePhotoButton;
	private ProfileAvatar photoPreview;
	private FlowPanel photoPanel;
	private FormPanel photoForm;
	private FieldSection photoSection;
	private TagSection tagSection;
	private FieldSection tagFieldSection;
	private Button confirmButton;
	private Button exitButton;
	private String initialBio;
	private boolean hasInitialPhoto;
	private boolean photoRemovalRequested = false;
	private List<Tag> initialTags;
	private boolean isSaving = false;
	private boolean photoSaved = false;
	private InlineNotice errorBox;
	private ErrorList generalErrors;
	private FormErrors<ProfileError> formErrors;
	private static final String PHOTO_BUTTON_REMOVE_TEXT = "Rimuovi la foto";
	private static final String PHOTO_BUTTON_CANCEL = "Annulla la rimozione";
	private static final String DEFAULT_PICTURE_PATH = "images/profile-picture-default.jpg";
	private static final String PHOTO_HINT = "Clicca sull'immagine per sceglierne una nuova";

	/**
	 * Il costruttore che inizzializza tutto il form con dati di utente,
	 * crea i componenti graffici e configura la gestione delle modifiche
	 * @param user           l'utente per cui viene creato il form
	 * @param title          La stringa da utilizzare come titolo
	 * @param description    La stringa da utilizzare come descrizione
	 * @param exitButtonText La stringa da utilizzare sul bottone utilizzato per uscire senza salvare
	 * @param exitRoute      La route a cui verra' ridiretto l'utente una volta confermato l'uscita .
	 * @param successRoute   La route a cui verra' ridiretto l'utente una volta salvate le modifiche.
	 */

	public ProfileForm(User user, String title, String description, String exitButtonText, Route exitRoute, Route successRoute){
		this.user = user;
		this.successRoute = successRoute;
		FlowPanel mainPanel = new FlowPanel();
		mainPanel.setStyleName("form");

		FlowPanel header = new FlowPanel();
		header.setStyleName("profile-form-header");
		header.add(new HTML("<h1>" + SafeHtmlUtils.htmlEscape(title) + "</h1>"));
		Label descriptionLabel = new Label(description);
		descriptionLabel.setStyleName("form-subtitle");
		header.add(descriptionLabel);

		this.confirmButton = new Button("Conferma");
		confirmButton.setStyleName("btn");
		confirmButton.addStyleName("btn-primary");
		confirmButton.setEnabled(false);
		confirmButton.addClickHandler(event -> saveChanges());

		this.initialBio = user.getBio() == null ? "" : user.getBio();
		this.bioField = new TextArea();
		this.bioField.setText(initialBio);
		this.bioField.getElement().setPropertyString("placeholder", "Inserire la biografia");
		this.bioSection = new FieldSection("Biografia", bioField, "Massimo " + ProfileValidator.MAX_BIO_LENGTH + " caratteri");
		bioField.addKeyUpHandler(event -> validateBiography());
		bioField.addValueChangeHandler(event -> validateBiography());

		this.hasInitialPhoto = user.getPhoto() != null && !user.getPhoto().isEmpty();
		this.photoPreview = new ProfileAvatar();
		this.photoPreview.addStyleName("profile-form-avatar");
		this.photoPreview.setAction("Scegli una foto", () -> photoUpload.getElement().<InputElement>cast().click());
		this.photoPreview.show(user);

		this.removePhotoButton = new Button("Rimuovi la foto");
		removePhotoButton.setStyleName("btn");
		removePhotoButton.setEnabled(hasInitialPhoto);
		removePhotoButton.addClickHandler(event -> {
			photoSaved = false;
			if (photoRemovalRequested){
				photoRemovalRequested = false;
				showSavedPhoto();
			} else{
				photoRemovalRequested = hasInitialPhoto;
				resetPhotoUpload();
				showPlaceholder();
			}
			updatePhotoControls();
			updateConfirmState();
		});
		// Multipart form
		this.photoForm = new FormPanel();
		photoForm.setEncoding(FormPanel.ENCODING_MULTIPART);
		photoForm.setMethod(FormPanel.METHOD_POST);
		photoForm.setAction(GWT.getModuleBaseURL() + "upload-photo");
		photoForm.addStyleName("profile-form-file");
		//Gestione degli errori o successo
		photoForm.addSubmitCompleteHandler(event -> {
			String result = event.getResults() == null ? "" : event.getResults().trim();

			if (PhotoUpload.SUCCESS.equals(result)){
				photoSaved = true;
				saveProfileDataIfNeeded();
			} else{
				ProfileError error = PhotoUpload.errorOf(result);
				if (error != null) photoRejected(error);
				else if (AuthError.NOT_AUTHENTICATED.name().equals(result))
					saveFailed(new AuthException(AuthError.NOT_AUTHENTICATED));
				else saveFailed(
						new RuntimeException(result.isEmpty() ? "Caricamento dell'immagine non riuscito" : result)
					);
			}
		});
		this.photoUpload = createPhotoUpload(); // File input
		photoForm.setWidget(photoUpload);

		FlowPanel photoControls = new FlowPanel();
		photoControls.setStyleName("profile-form-photo-controls");
		photoControls.add(photoForm);
		photoControls.add(removePhotoButton);

		this.photoPanel = new FlowPanel(); // Container
		photoPanel.setStyleName("profile-form-photo");
		photoPanel.add(photoPreview);
		photoPanel.add(photoControls);

		this.photoSection = new FieldSection("Immagine", photoPanel, PHOTO_HINT);

		this.initialTags = user.getTag() == null ? new ArrayList<>() : new ArrayList<>(user.getTag());
		this.tagSection = new TagSection(false);
		tagSection.setValue(initialTags, false);
		this.tagFieldSection = new FieldSection("Tag", tagSection, "Scrivi un tag e premi Invio per aggiungerlo");
		tagSection.addValueChangeHandler(event -> updateConfirmState());
		tagSection.setOnRemoveRequested(tag -> personalizationService.getAdvertsUsingTag(tag,new AsyncCallback<>() {
                @Override
                public void onSuccess(List<String> advertIds) {
                    if (advertIds.isEmpty()) {
                        tagSection.remove(tag);
                    }
                    else {
                        tagFieldSection.clearErrors();
                        String message = TagError.USED_IN_ANNOUNCEMENT.getMessage() + " Tag utilizzato in seguenti annunci: " + String.join(", ", advertIds);
                        tagFieldSection.showError(message);
                    }
                    updateConfirmState();
                }

                @Override
                public void onFailure(Throwable caught) {
                    if(App.redirectIfSessionExpired(caught)){
                        return;
                    }
                    errorBox.setShown(true);
                }
            }
        ));

		//Definizione degli errori
		this.generalErrors = new ErrorList();
		this.formErrors = new FormErrors<>(generalErrors, error -> switch (error){
			case BIO_TOO_LONG -> bioSection;
			case IMAGE_FORMAT, IMAGE_TOO_LARGE -> photoSection;
			case DUPLICATE_TAGS -> tagFieldSection;
			}, ProfileError::getMessage );
		this.exitButton = new Button(exitButtonText);
		exitButton.setStyleName("btn");
		exitButton.addStyleName("profile-form-exit");
		this.errorBox = new InlineNotice(new ErrorBox("Impossibile salvare le modifiche. Riprova."));
		errorBox.setShown(false);

		FlowPanel actions = new FlowPanel();
		actions.setStyleName("form-actions");
		actions.add(exitButton);
		actions.add(confirmButton);

		mainPanel.add(header);
		mainPanel.add(bioSection);
		mainPanel.add(photoSection);
		mainPanel.add(tagFieldSection);
		mainPanel.add(generalErrors);
		mainPanel.add(errorBox);
		mainPanel.add(actions);

		initWidget(mainPanel);
		App.setFormListener(this);
		exitButton.addClickHandler(event -> App.navigate(exitRoute));
		updateConfirmState();
	}

	/**
	 * Legge il file immagine selezionato tramite la FileReader API del browser
	 * e aggiorna l'anteprima utilizzando un Data URL.
	 * <p>
	 * La lettura avviene in modo asincrono tramite JSNI.
	 * Se il file non è un'immagine o l'input viene sostituito
	 * prima del completamento, l'anteprima non viene aggiornata.
	 * </p>
	 * @param input   l'elemento HTML contenente il file selezionato
	 * @param preview il widget Image da aggiornare
	 */
	private static native void readPhotoPreview(com.google.gwt.dom.client.Element input, Image preview) /*-{
		var file = input.files && input.files[0];

		if (!file) {
			return;
		}

		// Only try to preview images
		if (!file.type || !file.type.startsWith("image/")) {
			return;
		}

		var reader = new $wnd.FileReader();

		reader.onload = function (event) {

			// Ignore old previews if the input was replaced
			if (!input.parentNode ||
				!input.files ||
				input.files[0] !== file) {
				return;
			}

			preview.@com.google.gwt.user.client.ui.Image::setUrl(Ljava/lang/String;)(event.target.result);
		};

		reader.readAsDataURL(file);
	}-*/;

	private boolean bioChanged(){
		return !bioField.getText().equals(initialBio);
	}

	private boolean photoChanged(){
		boolean newPhotoSelected = photoUpload.getFilename() != null && !photoUpload.getFilename().isEmpty();

		return newPhotoSelected || (photoRemovalRequested && hasInitialPhoto);
	}

	private boolean tagChanged(){
		List<Tag> currentTags = tagSection.getValue();
		if (currentTags.size() != initialTags.size()) return true;

		for (Tag initial : initialTags){
			if (TagValidator.findEquivalent(currentTags, initial.getName()) == null)
                return true;
		}
		return false;
	}

	private boolean isChangeValid(){
		return ProfileValidator.validateBio(bioField.getText()) == null;
	}

	private void validateBiography(){
		ProfileError error = ProfileValidator.validateBio(bioField.getText());
		bioSection.clearErrors();
		if (error != null){
			bioSection.showError(error.getMessage());
		}
		updateConfirmState();
	}

	private void updateConfirmState(){
		confirmButton.setEnabled(hasPendingChanges() && isChangeValid() && !isSaving);
	}

	/**
	 * Mostra l'anteprima dell'immagine selezionata senza caricarla sul server.
	 * @param upload il widget contenente il file selezionato
	 */
	private void previewSelectedPhoto(FileUpload upload){
		readPhotoPreview(upload.getElement(), photoPreview);
	}

	private FileUpload createPhotoUpload(){
		FileUpload upload = new FileUpload();
		upload.setName(PhotoUpload.FIELD_NAME);
		upload.getElement().setAttribute("accept", PhotoFormat.acceptAttribute());

		upload.addChangeHandler(event -> {
			photoSaved = false;
			boolean selected = upload.getFilename() != null && !upload.getFilename().isEmpty();
			if (selected){
				photoRemovalRequested = false;
				previewSelectedPhoto(upload);
			} else if (!photoRemovalRequested){
				showSavedPhoto();
			}

			updatePhotoControls();
			updateConfirmState();
		});

		return upload;
	}

	private void resetPhotoUpload(){
		photoUpload = createPhotoUpload();
		photoForm.setWidget(photoUpload);
	}

	/** Mostra il segnaposto al posto dell'immagine del profilo. */
	private void showPlaceholder(){
		photoPreview.setUrl(GWT.getHostPageBaseURL() + DEFAULT_PICTURE_PATH);
	}

	/** Mostra l'immagine salvata del profilo, o il segnaposto se l'utente non ne ha una. */
	private void showSavedPhoto(){
		if (hasInitialPhoto) photoPreview.show(user);
		else showPlaceholder();
	}

	/**
	 * Aggiorna il pulsante e il suggerimento della foto:
	 * <p>
	 * il pulsante mostra {@link #PHOTO_BUTTON_REMOVE_TEXT} se c'è una foto da rimuovere,
	 * {@link #PHOTO_BUTTON_CANCEL} dopo la richiesta di rimozione;
	 * il suggerimento mostra il nome del file scelto, o {@link #PHOTO_HINT} se non ce n'è uno.
	 * </p>
	 */
	private void updatePhotoControls(){
		photoSection.setHint(hasSelectedPhoto() ? selectedPhotoName() : PHOTO_HINT);
		if (photoRemovalRequested){
			removePhotoButton.setText(PHOTO_BUTTON_CANCEL);
			removePhotoButton.setEnabled(!photoSaved);
		} else{
			removePhotoButton.setText(PHOTO_BUTTON_REMOVE_TEXT);
			removePhotoButton.setEnabled(hasSelectedPhoto() || hasInitialPhoto);
		}
	}

	/**
	 * Gestisce l'immagine rifiutata dal server:
	 * <p> scarta il file selezionato, ripristina l'anteprima dell'immagine salvata e mostra l'errore. </p>
	 * @param error motivo del rifiuto
	 */
	private void photoRejected(ProfileError error){
		isSaving = false;
		resetPhotoUpload();
		showSavedPhoto();
		updatePhotoControls();
		updateConfirmState();
		formErrors.show(List.of(error));
	}

	private boolean hasSelectedPhoto(){
		return photoUpload.getFilename() != null
				&& !photoUpload.getFilename().isEmpty();
	}

	/** @return il nome del file scelto */
	private String selectedPhotoName(){
		String path = photoUpload.getFilename();
		return path.substring(Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\')) + 1);
	}

	private void saveSucceeded(){
		isSaving = false;

		App.clearFormListener();
		App.navigate(successRoute);
	}

	private void saveFailed(Throwable caught){
		isSaving = false;
		updateConfirmState();
		if (App.redirectIfSessionExpired(caught)) return;

		if (caught instanceof ProfileException exception){
			formErrors.show(Collections.singletonList(exception.getError()));

		} else if (caught instanceof TagException exception){
			formErrors.clear();
			formErrors.showError(tagFieldSection, exception.getError().getMessage());
		} else{
			errorBox.setShown(true);
		}
	}

	/** Metodo che chiama il servizio RPC di {@link PersonalizationService} */
	private void saveProfileData(){
		personalizationService.updateProfile(
				bioField.getText(),
				new ArrayList<>(tagSection.getValue()),
				new AsyncCallback<>(){
					@Override
					public void onSuccess(User updatedUser){
						saveSucceeded();
					}
					@Override
					public void onFailure(Throwable caught){
						saveFailed(caught);
					}
				}
		);
	}

	/** Se ci sono modifiche pendenti, salva i dati del profilo. */
	private void saveProfileDataIfNeeded(){
		if (bioChanged() || tagChanged())
			saveProfileData();
		else saveSucceeded();
	}

	private void removePhoto(){
		personalizationService.removePhoto(
				new AsyncCallback<>(){
					@Override
					public void onSuccess(User updatedUser){
						photoSaved = true;
						updatePhotoControls();
						saveProfileDataIfNeeded();
					}
					@Override
					public void onFailure(Throwable caught){
						saveFailed(caught);
					}
				}
		);
	}

	private void saveChanges(){
		if (isSaving || !hasPendingChanges() || !isChangeValid()){
			return;
		}
		formErrors.clear();
		errorBox.setShown(false);

		isSaving = true;
		updateConfirmState();
		if (photoSaved){
			saveProfileDataIfNeeded();
		} else if (hasSelectedPhoto()){
			photoForm.submit();
		} else if (photoRemovalRequested && hasInitialPhoto){
			removePhoto();
		} else{
			saveProfileDataIfNeeded();
		}
	}

	/** Porta il focus sul campo di inserimento dei tag. */
	public void focusTags(){
		tagSection.focus();
	}

	/** {@inheritDoc} */
	@Override
	public boolean hasPendingChanges(){
		return bioChanged() || photoChanged() || tagChanged();
	}
}
