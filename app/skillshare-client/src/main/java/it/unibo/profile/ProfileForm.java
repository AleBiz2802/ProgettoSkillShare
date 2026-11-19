package it.unibo.profile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;
import it.unibo.HasChanges;
import it.unibo.App;
import it.unibo.Route;
import it.unibo.form.ErrorBox;
import it.unibo.form.ErrorList;
import it.unibo.form.FieldSection;
import it.unibo.form.FormErrors;
import it.unibo.skill.Tag;
import it.unibo.skill.TagException;
import it.unibo.skill.TagSection;
import it.unibo.skill.TagValidator;

/**
 * Componente riutilizzabile per la personalizzazione e la modifica del profilo utente.
 * Classe che si occupa di creare il form, apprendere le dati e verifica i cambiamenti
 *  (tramite {@link ProfileValidator},{@link TagValidator},{@link PhotoStorage})
 * <p>
 * Implementa {@link HasChanges} per rilevare le modifiche non salvate
 * </p>
 * @implNote La foto viene inviata tramite PhotoUploadServlet,
 * mentre la biografia e le competenze vengono aggiornate
 * attraverso il servizio di personalizzazione.
 */

public class ProfileForm extends Composite implements HasChanges {

    private TextArea bioField;
    private FieldSection bioSection;

    private FileUpload photoUpload;
    private Button removePhotoButton;
    private ProfilePhoto photoPreview;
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
    private final Utente user;
    private boolean photoSaved = false;

    private ErrorBox errorBox;
    private ErrorList generalErrors;
    private FormErrors<ProfileError> formErrors;

    private final Route successRoute;

    private final PersonalizationServiceAsync personalizationService = GWT.create(PersonalizationService.class);

    private boolean bioChanged(){
        return !bioField.getText().equals(initialBio);
    }
    
    private boolean photoChanged(){
        boolean newPhotoSelected = photoUpload.getFilename() != null && !photoUpload.getFilename().isEmpty();

        return newPhotoSelected || (photoRemovalRequested && hasInitialPhoto);
    }

    private boolean tagChanged() {
        List<Tag> currentTags = tagSection.getValue();

        if (currentTags.size() != initialTags.size()) {
            return true;
        }

        for (Tag initial : initialTags) {
            boolean found = false;

            for (Tag current : currentTags) {
                if (TagValidator.areEquivalent(
                        initial.getName(),
                        current.getName())) {
                    found = true;
                    break;
                }
            }

            if (!found) {
                return true;
            }
        }

        return false;
    }

    private boolean isChangeValid() {
        return ProfileValidator.validateBio(bioField.getText()) == null;
    }

    private void validateBiography() {
        ProfileError error = ProfileValidator.validateBio(bioField.getText());

        bioSection.clearErrors();

        if (error != null) {
            bioSection.showError("La biografia non può superare "+ ProfileValidator.MAX_BIO_LENGTH + " caratteri.");
        }

        updateConfirmState();
    }

    private void updateConfirmState() {
        confirmButton.setEnabled( hasPendingChanges()&& isChangeValid()&& !isSaving);
    }

    /**
     * Mostra l'anteprima dell'immagine selezionata senza caricarla sul server.
     *
     * @param upload il widget contenente il file selezionato
     */
    private void previewSelectedPhoto(FileUpload upload) {
        readPhotoPreview(upload.getElement(),photoPreview );
    }

    /** 
    * Legge il file immagine selezionato tramite la FileReader API del browser
    * e aggiorna l'anteprima utilizzando un Data URL.
    * <p>
    * La lettura avviene in modo asincrono tramite JSNI.
    * Se il file non è un'immagine o l'input viene sostituito
    * prima del completamento, l'anteprima non viene aggiornata.
    * </p>
    *
    * @param input l'elemento HTML contenente il file selezionato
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

        reader.onload = function(event) {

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

    private FileUpload createPhotoUpload() {
        FileUpload upload = new FileUpload();
        upload.setName("foto");
        upload.getElement().setAttribute("accept","image/png,image/jpeg,image/gif,image/webp");

        upload.addChangeHandler(event -> {
            photoSaved = false;
            boolean selected = upload.getFilename() != null && !upload.getFilename().isEmpty();
            if(selected){
                photoRemovalRequested = false;
                previewSelectedPhoto(upload);
            }
            else if (!photoRemovalRequested) {
                photoPreview.show(user);
            }

            removePhotoButton.setEnabled(selected || (hasInitialPhoto && !photoRemovalRequested));
            updateConfirmState();
        });

        return upload;
    }

    private void resetPhotoUpload() {

        photoUpload = createPhotoUpload();
        photoForm.setWidget(photoUpload);
    }
    private boolean hasSelectedPhoto() {
        return photoUpload.getFilename() != null
                && !photoUpload.getFilename().isEmpty();
    }

    private void saveSucceeded() {
        isSaving = false;

        App.clearFormListener();
        App.navigate(successRoute);
    }

    private void saveFailed(Throwable caught) {
        isSaving = false;
        updateConfirmState();

        if (App.redirectIfSessionExpired(caught)) {
            return;
        }

        if (caught instanceof ProfileException) {
            ProfileException exception = (ProfileException) caught;
             formErrors.show(Collections.singletonList(exception.getError()) );

        } else if (caught instanceof TagException) {
            TagException exception = (TagException) caught;
            formErrors.clear();
            formErrors.showError(tagFieldSection,exception.getError().getMessage());
        } else {
            errorBox.setShown(true);
        }
    }
    /**
     * Metodo che chiama il servizio RPC di {@link PerosnalizzationService}
     */
    private void saveProfileData() {
        personalizationService.updateProfile(bioField.getText(),new ArrayList<>(tagSection.getValue()),new AsyncCallback<Utente>() {

                @Override
                public void onSuccess(Utente updatedUser) {
                    saveSucceeded();
                }

                @Override
                public void onFailure(Throwable caught) {
                    saveFailed(caught);
                }
            }
        );
    }
    /**
     * Per evitare chiamate RPC extra, verifica che il cambiamento del foto da solo non invoca la chiamata RPC
     */
    private void saveProfileDataIfNeeded() {
        if (bioChanged() || tagChanged()) {
            saveProfileData();
        } else {
            saveSucceeded();
        }
    }

    private void removePhoto() {
        personalizationService.removePhoto(
            new AsyncCallback<Utente>() {

                @Override
                public void onSuccess(Utente updatedUser) {
                    photoSaved = true;
                    saveProfileDataIfNeeded();
                }

                @Override
                public void onFailure(Throwable caught) {
                    saveFailed(caught);
                }
            }
        );
    }

    private void saveChanges(){
        if (isSaving || !hasPendingChanges() || !isChangeValid()) {
            return;
        }
        formErrors.clear();
        errorBox.setShown(false);

        isSaving = true;
        updateConfirmState();
        if (photoSaved) {
            // Photo already saved; retry only biography/tags
            saveProfileDataIfNeeded();
        }
        else if (hasSelectedPhoto()) {
            photoForm.submit();
        }
        else if (photoRemovalRequested && hasInitialPhoto) {
            removePhoto();
        }
        else {
            saveProfileDataIfNeeded();
        }
    }
    /**
     * Il costruttore che inizzializza tutto il form con dati di utente, crea i componenti graffici e configura la gestione delle modifiche
     * 
     * @param user l'utente per cui viene creato il form
     * @param title La stringa da utilizzare come titolo
     * @param description La stringa da utilizzare come descrizione
     * @param exitButtonText La stringa da utilizzare sul bottone utilizzato per uscire senza salvare
     * @param exitRoute La route a cui verra' ridiretto l'utente una volta confermato l'uscita.
     * @param successRoute La route a cui verra' ridiretto l'utente una volta completa il form.
     */

    public ProfileForm(Utente user, String title, String description, String exitButtonText, Route exitRoute, Route successRoute){
        
        this.user = user;
        this.successRoute = successRoute;
        VerticalPanel mainPanel = new VerticalPanel();

        Label titleLabel = new Label(title);
        Label descriptionLabel = new Label(description);

        this.confirmButton = new Button("Conferma");
        confirmButton.setEnabled(false);
        confirmButton.addClickHandler(event -> saveChanges());

        this.initialBio = user.getBio() == null? "" : user.getBio();
        this.bioField = new TextArea();
        this.bioField.setText(initialBio);
        this.bioField.getElement().setPropertyString("placeholder", "Inserire la biografia");

        this.bioSection = new FieldSection("Biografia",bioField, "Massimo " + ProfileValidator.MAX_BIO_LENGTH + " caratteri");
        bioField.addKeyUpHandler(event -> validateBiography());
        bioField.addValueChangeHandler(event -> validateBiography());

        this.hasInitialPhoto = user.getFoto() != null && !user.getFoto().isEmpty();
        this.photoPreview = new ProfilePhoto();
        this.photoPreview.show(user);

        this.removePhotoButton = new Button("Rimuovi la foto");
        removePhotoButton.setEnabled(hasInitialPhoto);
        removePhotoButton.addClickHandler(event ->{
            photoSaved = false;
            photoRemovalRequested = hasInitialPhoto;

            resetPhotoUpload();

            photoPreview.setUrl(GWT.getHostPageBaseURL() + "images/profile-picture-default.jpg");
            removePhotoButton.setEnabled(false);

            updateConfirmState();
        });

        // Multipart form
        this.photoForm = new FormPanel();
        photoForm.setEncoding(FormPanel.ENCODING_MULTIPART);
        photoForm.setMethod(FormPanel.METHOD_POST);
        photoForm.setAction(GWT.getModuleBaseURL() + "upload-photo");
        //Gestione degli errori o successo
        photoForm.addSubmitCompleteHandler(event -> {
        String result = event.getResults();

        if (result != null && result.contains("UPLOAD_SUCCESS")) {
            photoSaved = true;
            saveProfileDataIfNeeded();
        } 
        else if (result != null && result.contains("IMAGE_FORMAT")) {
            isSaving = false;
            updateConfirmState();

            formErrors.show(Collections.singletonList(ProfileError.IMAGE_FORMAT) );

        } 
        else if (result != null && result.contains("IMAGE_TOO_LARGE")) {
            isSaving = false;
            updateConfirmState();

            formErrors.show(Collections.singletonList(ProfileError.IMAGE_TOO_LARGE));
        }
        else {
            saveFailed(new RuntimeException(result == null? "Caricamento dell'immagine non riuscito": result));
        }
    });

        // File input
        this.photoUpload = createPhotoUpload();
        photoForm.setWidget(photoUpload);

        // Container
        this.photoPanel = new FlowPanel();
        
        photoPanel.add(photoPreview);
        photoPanel.add(photoForm);
        photoPanel.add(removePhotoButton);

        this.photoSection = new FieldSection("Immagine",photoPanel);
        

        this.initialTags = user.getTag() == null? new ArrayList<>() : new ArrayList<>(user.getTag());
        this.tagSection = new TagSection(false);
        tagSection.setValue(initialTags, false);
        this.tagFieldSection = new FieldSection("Tag",tagSection);
        tagSection.addValueChangeHandler(event -> updateConfirmState());

        //Definizione degli errori
        this.generalErrors = new ErrorList();

        this.formErrors = new FormErrors<>(generalErrors,

            // Decide which field displays the error
            error -> {
                switch (error) {
                    case BIO_TOO_LONG:
                        return bioSection;

                    case IMAGE_FORMAT:
                    case IMAGE_TOO_LARGE:
                        return photoSection;

                    case DUPLICATE_TAGS:
                        return tagFieldSection;

                    default:
                        return null;
                }
            },

            // Convert error codes into readable messages
            error -> {
                switch (error) {
                    case BIO_TOO_LONG:
                        return "La biografia non può superare " + ProfileValidator.MAX_BIO_LENGTH+ " caratteri.";

                    case IMAGE_FORMAT:
                        return "Formato immagine non supportato.";

                    case IMAGE_TOO_LARGE:
                        return "L'immagine supera la dimensione massima consentita.";

                    case DUPLICATE_TAGS:
                        return "Non puoi inserire due tag equivalenti.";

                    default:
                        return "Errore durante la modifica del profilo.";
                }
            }
        );

        this.exitButton = new Button(exitButtonText);
        this.errorBox = new ErrorBox( "Impossibile salvare le modifiche. Riprova.");
        errorBox.setShown(false);
    

        mainPanel.add(titleLabel);
        mainPanel.add(descriptionLabel);
        mainPanel.add(bioSection);
        mainPanel.add(photoSection);
        mainPanel.add(tagFieldSection);
        mainPanel.add(generalErrors);
        mainPanel.add(errorBox);
        mainPanel.addStyleName("form-page");
        mainPanel.add(confirmButton);
        mainPanel.add(exitButton);

        initWidget(mainPanel);
        App.setFormListener(this);
        exitButton.addClickHandler(event -> App.navigate(exitRoute));
        updateConfirmState();
    }

    /** @InheritDoc */
    @Override
     public boolean hasPendingChanges() {
        return bioChanged()||photoChanged()||tagChanged();
     }
}
