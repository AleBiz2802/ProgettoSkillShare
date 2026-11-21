package it.unibo.adv;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;
import it.unibo.App;
import it.unibo.HasChanges;
import it.unibo.Page;
import it.unibo.Route;
import it.unibo.adv.calendar.TimeSlotEditor;
import it.unibo.form.ErrorList;
import it.unibo.form.FieldSection;
import it.unibo.form.FormErrors;
import it.unibo.profile.Utente;
import it.unibo.skill.Tag;
import it.unibo.skill.TagPicker;
import it.unibo.skill.TagSection;

import java.util.ArrayList;
import java.util.List;

/**
 * Modulo <i>Nuovo annuncio</i>.
 * <p>
 * Alla conferma l'annuncio viene validato con {@link AdvValidator#validate(Advert, java.util.Collection)}
 * e pubblicato con {@link AdvService#publish(Advert)};
 * </p><p>
 * Gli errori sono mostrati accanto ai rispettivi campi
 * e i valori inseriti restano nel modulo.
 * </p>
 * @implNote Implementa {@link HasChanges}: il modulo si registra con {@link App#setFormListener(HasChanges)}
 * all'apertura e si cancella con {@link App#clearFormListener()} dopo la pubblicazione.
 */
public class NewAdvGUI implements HasChanges, Page{
    private static final String GENERIC_ERROR = "Si è verificato un errore, riprova più tardi";
    private static final String PAGE_TITLE = "Nuovo annuncio";
    static{
        StyleInjector.inject(NewAdvResources.INSTANCE.css().getText());
    }
    private final AdvServiceAsync advService = GWT.create(AdvService.class);
    private final List<Tag> profileTags = new ArrayList<>();

    private final TextBox titleBox = new TextBox();
    private final TextArea descriptionBox = new TextArea();
    private final TagPicker taughtTagPicker = new TagPicker();
    private final TagSection requestedSection = new TagSection(false);
    private final TimeSlotEditor availabilityEditor = new TimeSlotEditor();
    private final FieldSection titleField = new FieldSection("Titolo", titleBox).inline();
    private final FieldSection descriptionField = new FieldSection("Descrizione", descriptionBox);
    private final FieldSection taughtField = new FieldSection("Competenze insegnate", taughtTagPicker);
    private final FieldSection requestedField = new FieldSection("Controprestazione", requestedSection);
    private final FieldSection availabilityField = new FieldSection("Disponibilità", availabilityEditor, "Trascina su un giorno per creare una fascia.");
    private final ErrorList generalErrors = new ErrorList();
    private final FormErrors<AdvError> formErrors = new FormErrors<>(generalErrors, (error) -> switch (error){
        case TITLE_MISSING -> titleField;
        case TAUGHT_SKILLS_MISSING, SKILL_NOT_IN_PROFILE, NO_PROFILE_TAGS -> taughtField;
        case REQUESTED_SKILLS_MISSING, INVALID_REQUESTED_SKILL -> requestedField;
        case AVAILABILITY_MISSING, TIME_SLOT_TOO_SHORT, INVALID_TIME_SLOT, TIME_SLOT_DUPLICATE -> availabilityField;
        case ADVERT_NOT_AVAILABLE -> null; // Errore generale del modulo non associato ad un campo
    }, AdvError::getMessage);
    private final Button publishButton = new Button("Pubblica");

    /**
     * Costruisce il modulo per l'utente indicato.
     * @param user l'utente autenticato
     */
    public NewAdvGUI(Utente user){
        if (user != null && user.getTag() != null) 
            profileTags.addAll(user.getTag());
        taughtTagPicker.setOptions(profileTags);
    }

    /**
     * Verifica se almeno un campo del modulo è stato compilato.
     * @return {@code true} se ci sono valori non pubblicati, <br> {@code false} se il modulo è vuoto
     */
    @Override
    public boolean hasPendingChanges(){
        return  !titleBox.getText().trim().isEmpty() ||
                !descriptionBox.getText().trim().isEmpty() ||
                !taughtTagPicker.getValue().isEmpty() ||
                !requestedSection.getValue().isEmpty() ||
                !availabilityEditor.getValue().isEmpty();
    }

    /** Mostra il modulo vuoto e lo registra come modulo attivo. */
    @Override
    public void show(){
        RootPanel.get().clear();

        titleBox.addKeyUpHandler(event -> titleField.clearErrors());
        descriptionBox.setVisibleLines(5);

        taughtTagPicker.addValueChangeHandler(event -> taughtField.clearErrors());
        requestedSection.addValueChangeHandler(event -> requestedField.clearErrors());
        availabilityEditor.addValueChangeHandler(event -> availabilityField.clearErrors());

        publishButton.setStyleName("btn");
        publishButton.addStyleName("btn-primary");
        publishButton.addClickHandler(event -> publish());
        Button cancelButton = new Button("Annulla");
        cancelButton.setStyleName("btn");
        cancelButton.addStyleName("btn-danger");
        cancelButton.addClickHandler(event -> App.navigate(Route.HOME));
        FlowPanel actions = new FlowPanel();
        actions.setStyleName("form-actions");
        actions.add(cancelButton);
        actions.add(publishButton);

        FlowPanel form = new FlowPanel();
        form.setStyleName("adv-form");
        form.add(new HTML("<h1>" + PAGE_TITLE + "</h1>"));
        form.add(titleField);
        form.add(descriptionField);
        form.add(taughtField);
        form.add(requestedField);
        form.add(availabilityField);
        form.add(actions);
        form.add(generalErrors);
        RootPanel.get().add(form);

        if (profileTags.isEmpty())
            formErrors.show(List.of(AdvError.NO_PROFILE_TAGS));
        App.setFormListener(this);
    }

    /** @return l'annuncio con i valori attuali del modulo */
    private Advert buildAdvert(){
        Advert adv = new Advert();
        adv.setTitle(titleBox.getText());
        adv.setDescription(descriptionBox.getText());
        adv.setTaughtSkills(taughtTagPicker.getValue());
        adv.setRequestedSkills(requestedSection.getValue());
        adv.setAvailability(availabilityEditor.getValue());
        return adv;
    }

    /**
     * Valida l'annuncio con le regole condivise con il server.
     * @param adv l'annuncio da validare
     * @return gli errori riscontrati; con il profilo senza tag solo {@link AdvError#NO_PROFILE_TAGS}
     * che è bloccante e non risolvibile in questo modulo
     */
    private List<AdvError> validate(Advert adv){
        if (profileTags.isEmpty())
            return List.of(AdvError.NO_PROFILE_TAGS);
        return AdvValidator.validate(adv, profileTags);
    }

    /** Conferma del modulo: valida e, se l'annuncio è conforme, lo invia al server. */
    private void publish(){
        Advert adv = buildAdvert();
        List<AdvError> errors = validate(adv);
        formErrors.show(errors);
        if (!errors.isEmpty()) return;
        // L'annuncio è conforme: invia al server
        publishButton.setEnabled(false);
        advService.publish(adv, new AsyncCallback<>(){
            @Override
            public void onFailure(Throwable caught){
                publishButton.setEnabled(true);
                if (App.redirectIfSessionExpired(caught)) return;
                if (caught instanceof AdvException advException)
                    formErrors.show(advException.getErrors());
                else generalErrors.show(GENERIC_ERROR);
            }

            @Override
            public void onSuccess(Advert published){
                App.clearFormListener();
                App.navigate(Route.HOME); // TODO: reindirizzare a pagina degli annunci
            }
        });
    }
}
