package it.unibo.adv;

import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.TextArea;
import com.google.gwt.user.client.ui.TextBox;
import com.google.gwt.user.client.ui.Label;

import it.unibo.skill.TagValidator;
import it.unibo.adv.TimeSlot;
import it.unibo.adv.calendar.TimeSlotEditor;
import it.unibo.form.ErrorList;
import it.unibo.form.FieldSection;
import it.unibo.form.FormErrors;
import it.unibo.skill.Tag;
import it.unibo.skill.TagPicker;
import it.unibo.skill.TagSection;

import java.util.ArrayList;
import java.util.List;

/**
 * Componente condiviso per la pubblicazione
 * e la modifica degli annunci.
 */
public class AdvForm extends Composite {

    private Advert initialAdvert;

    private final List<Tag> profileTags = new ArrayList<>();

    private final TextBox titleBox = new TextBox();
    private final TextArea descriptionBox = new TextArea();

    private final TagPicker taughtTagPicker = new TagPicker();
    private final Label missingTagsWarning = new Label();
    private final TagSection requestedSection = new TagSection(false);
    private final TimeSlotEditor availabilityEditor = new TimeSlotEditor();

    private final FieldSection titleField = new FieldSection("Titolo", titleBox).inline();

    private final FieldSection descriptionField = new FieldSection("Descrizione", descriptionBox);

    private final FieldSection taughtField = new FieldSection("Competenze insegnate", taughtTagPicker);

    private final FieldSection requestedField = new FieldSection("Controprestazione", requestedSection);

    private final FieldSection availabilityField = new FieldSection("Disponibilità", availabilityEditor, "Trascina su un giorno per creare una fascia.");

    private final ErrorList generalErrors = new ErrorList();

    private final FormErrors<AdvError> formErrors = new FormErrors<>(generalErrors, error -> switch (error) {
        case TITLE_MISSING -> titleField;

        case TAUGHT_SKILLS_MISSING, SKILL_NOT_IN_PROFILE, NO_PROFILE_TAGS -> taughtField;

        case REQUESTED_SKILLS_MISSING, INVALID_REQUESTED_SKILL -> requestedField;

        case AVAILABILITY_MISSING, TIME_SLOT_TOO_SHORT, INVALID_TIME_SLOT, TIME_SLOT_DUPLICATE -> availabilityField;

        case ADVERT_NOT_AVAILABLE, INVALID_ADVERT -> null;
    }, AdvError::getMessage);

    private final FlowPanel container = new FlowPanel();

    /**
     * Crea il modulo usando i tag del profilo.
     */
    public AdvForm(List<Tag> tags) {

        if (tags != null) {
            profileTags.addAll(tags);
        }

        taughtTagPicker.setOptions(profileTags);
        descriptionBox.setVisibleLines(5);

        titleBox.addKeyUpHandler(event -> titleField.clearErrors());

        taughtTagPicker.addValueChangeHandler(event -> {
            taughtField.clearErrors();
            updateMissingTagsWarning();
        });

        requestedSection.addValueChangeHandler(event -> requestedField.clearErrors());

        availabilityEditor.addValueChangeHandler(event -> availabilityField.clearErrors());


        container.add(titleField);
        container.add(descriptionField);
        missingTagsWarning.setStyleName("form-warning");
        missingTagsWarning.setVisible(false);
        container.add(taughtField);
        container.add(missingTagsWarning);
        container.add(requestedField);
        container.add(availabilityField);

        initWidget(container);
    }

    /**
     * Aggiunge alla fine del modulo i pulsanti della pagina.
     */
    public void addActions(FlowPanel actions) {
        container.add(actions);
        container.add(generalErrors);
    }

    /**
     * Raccoglie i valori inseriti dall'utente.
     */
    public Advert buildAdvert() {

        Advert advert = new Advert();

        advert.setTitle(titleBox.getText());
        advert.setDescription(descriptionBox.getText());
        advert.setTaughtSkills(taughtTagPicker.getValue());
        advert.setRequestedSkills(requestedSection.getValue());
        advert.setAvailability(availabilityEditor.getValue());

        return advert;
    }

    /**
     * Valida i dati secondo le regole condivise
     * con il server.
     */
    public List<AdvError> validate(Advert advert) {

        if (profileTags.isEmpty()) {
            return List.of(AdvError.NO_PROFILE_TAGS);
        }

        return AdvValidator.validate(advert, profileTags);
    }

    /**
     * Mostra gli errori nei rispettivi campi.
     */
    public void showErrors(List<AdvError> errors) {
        formErrors.show(errors);
    }

    /**
     * Mostra un errore generale.
     */
    public void showGeneralError(String message) {
        generalErrors.show(message);
    }

    /**
     * Indica se il modulo contiene valori.
     */
    public boolean hasValues() {

        return !titleBox.getText().trim().isEmpty() || !descriptionBox.getText().trim().isEmpty() || !taughtTagPicker.getValue().isEmpty() || !requestedSection.getValue().isEmpty() || !availabilityEditor.getValue().isEmpty();
    }

    /**
     * Segnala l'assenza di competenze nel profilo.
     */
    public void checkProfileTags() {

        if (profileTags.isEmpty()) {
            showErrors(List.of(AdvError.NO_PROFILE_TAGS));
        }
    }

    /**
     * Precompila il modulo con i dati di un annuncio esistente.
     *
     * @param advert annuncio da modificare
     */
    public void setAdvert(Advert advert) {

        if (advert == null) {
            return;
        }

        titleBox.setText(advert.getTitle());
        descriptionBox.setText(advert.getDescription());


        List<Tag> availableOptions = new ArrayList<>(profileTags);
        List<String> missingNames = new ArrayList<>();

        if (advert.getTaughtSkills() != null) {
            for (Tag tag : advert.getTaughtSkills()) {

                if (tag == null || tag.getName() == null) {
                    continue;
                }

                boolean inProfile = profileTags.stream().anyMatch(profileTag -> TagValidator.areEquivalent(profileTag.getName(), tag.getName()));

                if (!inProfile && availableOptions.stream().noneMatch(option -> TagValidator.areEquivalent(option.getName(), tag.getName()))) {
                    availableOptions.add(tag);
                    missingNames.add(tag.getName());
                }
            }
        }

        taughtTagPicker.setOptions(availableOptions);
        taughtTagPicker.setValue(advert.getTaughtSkills(), false);

        updateMissingTagsWarning();

        requestedSection.setValue(advert.getRequestedSkills(), false);
        availabilityEditor.setValue(advert.getAvailability(), false);
        initialAdvert = buildAdvert();
    }

    /**
     * Verifica se i valori del modulo sono diversi da quelli iniziali.
     */
    public boolean hasPendingChanges() {

        if (hasPendingTagConfirmation()) {
            return true;
        }

        if (initialAdvert == null) {
            return hasValues();
        }

        Advert current = buildAdvert();

        return !java.util.Objects.equals(current.getTitle(), initialAdvert.getTitle()) || !java.util.Objects.equals(current.getDescription(), initialAdvert.getDescription()) || !sameTags(current.getTaughtSkills(), initialAdvert.getTaughtSkills()) || !sameTags(current.getRequestedSkills(), initialAdvert.getRequestedSkills()) || !sameSlots(current.getAvailability(), initialAdvert.getAvailability());
    }

    /**
     * Confronta due liste di tag indipendentemente dall'ordine.
     */
    private boolean sameTags(List<Tag> first, List<Tag> second) {

        if (first.size() != second.size()) {
            return false;
        }

        List<Tag> remaining = new ArrayList<>(second);

        for (Tag tag : first) {

            boolean found = false;

            for (int i = 0; i < remaining.size(); i++) {

                if (it.unibo.skill.TagValidator.areEquivalent(tag.getName(), remaining.get(i).getName())) {

                    remaining.remove(i);
                    found = true;
                    break;
                }
            }

            if (!found) {
                return false;
            }
        }

        return remaining.isEmpty();
    }

    /**
     * Confronta le fasce orarie indipendentemente dall'ordine.
     */
    private boolean sameSlots(List<TimeSlot> first, List<TimeSlot> second) {

        if (first.size() != second.size()) {
            return false;
        }

        List<TimeSlot> remaining = new ArrayList<>(second);

        for (TimeSlot slot : first) {

            boolean found = false;

            for (int i = 0; i < remaining.size(); i++) {

                TimeSlot other = remaining.get(i);

                if (slot.getDay() == other.getDay() && slot.getStartTime() == other.getStartTime() && slot.getEndTime() == other.getEndTime()) {

                    remaining.remove(i);
                    found = true;
                    break;
                }
            }

            if (!found) {
                return false;
            }
        }

        return remaining.isEmpty();
    }

    /**
     * Aggiorna l'avviso sulle competenze non più presenti nel profilo.
     */
    private void updateMissingTagsWarning() {

        List<String> missingNames = new ArrayList<>();

        for (Tag tag : taughtTagPicker.getValue()) {

            boolean inProfile = profileTags.stream().anyMatch(profileTag -> TagValidator.areEquivalent(profileTag.getName(), tag.getName()));

            if (!inProfile) {
                missingNames.add(tag.getName());
            }
        }

        missingTagsWarning.setVisible(!missingNames.isEmpty());

        if (missingNames.isEmpty()) {
            missingTagsWarning.setText("");
        } else {
            missingTagsWarning.setText("Queste competenze non sono più presenti nel tuo profilo: " + String.join(", ", missingNames) + ". Rimuovile dall'annuncio prima di salvare.");
        }
    }

    /**
     * Indica se una competenza è ancora in fase di conferma.
     */
    public boolean hasPendingTagConfirmation() {
        return requestedSection.isConfirming();
    }


}
