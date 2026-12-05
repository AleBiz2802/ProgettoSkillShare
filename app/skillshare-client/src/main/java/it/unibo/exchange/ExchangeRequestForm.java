package it.unibo.exchange;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.Button;

import it.unibo.App;
import it.unibo.AppCallback;
import it.unibo.adv.Advert;
import it.unibo.adv.TimeSlot;
import it.unibo.adv.calendar.TimeSlotSelector;
import it.unibo.notice.ErrorBox;
import it.unibo.form.ErrorList;
import it.unibo.form.FieldSection;
import it.unibo.form.FormErrors;
import it.unibo.notice.InlineNotice;
import it.unibo.notice.WarningBox;
import it.unibo.skill.Tag;
import it.unibo.skill.TagPicker;
import it.unibo.skill.TagValidator;

import java.util.ArrayList;
import java.util.Objects;
import java.util.Set;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Modulo condiviso dall'invio e dalla modifica delle richieste di scambio. Gestisce la selezione della fascia oraria,
 * della data della lezione e delle competenze di interesse, le verifiche di disponibilità, gli avvisi sulle
 * sovrapposizioni e la presentazione degli errori. Le GUI che utilizzano il modulo aggiungono i propri campi e le
 * azioni specifiche mediante addField e addActions.
 */
class ExchangeRequestForm extends Composite {
    private static final String DATE_HINT_NO_SLOT = "Scegli prima una fascia oraria";
    private static final String DATE_HINT = "Seleziona uno dei giorni disponibili";
    private static final String DATE_HINT_FAILED = "Impossibile verificare le date disponibili. Riprova.";

    static {
        StyleInjector.inject(ExchangeResources.INSTANCE.css().getText());
    }

    private final ExchangeRequestServiceAsync service = GWT.create(ExchangeRequestService.class);
    private final Advert advert;
    private TimeSlot initialSlot;
    private String initialDate;
    private Set<String> initialInterests;

    private final TimeSlotSelector slotSelector = new TimeSlotSelector();
    private final FieldSection slotField;
    private final LessonDatePicker datePicker = new LessonDatePicker();
    private final FieldSection dateField;
    private final TagPicker interestPicker = new TagPicker();
    private final FieldSection interestField;
    private final WarningBox overlapWarning = new WarningBox();
    private final WarningBox unavailableSelectionsWarning = new WarningBox();
    /** Data selezionata dopo la verifica delle disponibilità. */
    private String verifiedSelectedDate;
    /** Navigazione a cui appartiene il modulo. */
    private final int navigationId = App.getNavigationRequest();
    private final Button retryAvailabilityButton = new Button("Riprova");

    /** Errore imprevisto dell'operazione, che non riguarda i campi. */
    private final InlineNotice failure = new InlineNotice(new ErrorBox("Impossibile completare l'operazione. Riprova."));
    private final ErrorList generalErrors = new ErrorList();
    private final FormErrors<ExchangeRequestError> formErrors;
    /** Campi aggiunti da chi usa il modulo, per gli errori che li riguardano */
    private final Map<ExchangeRequestError,FieldSection> extraFields = new HashMap<>();
    private final FlowPanel container = new FlowPanel();
    /** Serve a ignorare le risposte alle sovrapposizioni superate da una nuova scelta */
    private int overlapRequest;
    /** Serve a ignorare le risposte relative a disponibilità superate. */
    private int availabilityRequest;
    private String pendingInitialDate;
    private boolean settingSlot;
    private static final String DATE_HINT_LOADING = "Verifica delle date disponibili in corso...";

    /**
     * Costruisce il modulo per un annuncio.
     * @param advert            annuncio a cui si riferisce la richiesta
     * @param selectedInterests competenze di interesse inizialmente selezionate
     */
    ExchangeRequestForm(Advert advert, List<Tag> selectedInterests) {
        this.advert = advert;

        slotSelector.setValue(advert.getAvailability());
        interestPicker.setOptions(advert.getTaughtSkills());
        interestPicker.setValue(selectedInterests, false);

        slotField = new FieldSection("Fascia oraria", slotSelector, "Seleziona una delle fasce di disponibilità");

        dateField = new FieldSection("Data della lezione", datePicker, DATE_HINT_NO_SLOT);
        retryAvailabilityButton.setStyleName("btn");
        retryAvailabilityButton.setVisible(false);
        retryAvailabilityButton.addClickHandler(event -> loadUnavailableDates());
        dateField.add(retryAvailabilityButton);

        interestField = new FieldSection("Competenze di interesse", interestPicker, "Seleziona le competenze che ti interessano.");

        formErrors = new FormErrors<>(generalErrors, this::fieldOf, ExchangeRequestError::getMessage);

        failure.setShown(false);
        overlapWarning.setVisible(false);
        unavailableSelectionsWarning.setVisible(false);

        slotSelector.addSelectionHandler(event -> onSlotSelected(event.getSelectedItem()));

        datePicker.addValueChangeHandler(event -> {
            verifiedSelectedDate = getLessonDate();

            if (verifiedSelectedDate != null) {
                pendingInitialDate = null;
            }

            dateField.clearErrors();
            onLessonChanged();
        });

        datePicker.addShowRangeHandler(event -> {
            if (!settingSlot) {
                loadUnavailableDates();
            }
        });
        interestPicker.addValueChangeHandler(event -> interestField.clearErrors());

        FlowPanel lessonRow = new FlowPanel();
        lessonRow.setStyleName("exchange-lesson-row");
        lessonRow.add(slotField);
        lessonRow.add(dateField);

        FlowPanel lesson = new FlowPanel();
        lesson.setStyleName("exchange-lesson");
        lesson.add(lessonRow);

        container.add(unavailableSelectionsWarning);
        container.add(lesson);
        container.add(overlapWarning);
        container.add(interestField);

        initWidget(container);
        rememberInitialValues();
    }

    /**
     * Costruisce il modulo con le selezioni ancora valide di una richiesta di scambio esistente.
     * @param advert   annuncio con disponibilità e competenze aggiornate
     * @param original richiesta da modificare
     */
    ExchangeRequestForm(Advert advert, ExchangeRequest original) {
        this(advert, original.getInterestedSkills());
        settingSlot = true;
        pendingInitialDate = original.getLessonDate();

        slotSelector.setSelected(original.getTimeSlot(), false);

        if (getTimeSlot() == null) {
            showUnavailableSelection("La fascia oraria originale non è più disponibile. " + "Seleziona una nuova fascia e una nuova data.");
        }

        List<String> unavailableSkills = new ArrayList<>();

        for (Tag skill : original.getInterestedSkills()) {
            if (TagValidator.findEquivalent(advert.getTaughtSkills(), skill.getName()) == null) {
                unavailableSkills.add(skill.getName());
            }
        }

        if (!unavailableSkills.isEmpty()) {
            showUnavailableSelection("Competenze non più disponibili: " + String.join(", ", unavailableSkills));
        }

        rememberInitialValues();
    }

    /** Inizializza il calendario della richiesta da modificare. */
    void initializeCalendar() {
        TimeSlot slot = getTimeSlot();

        if (slot == null) {
            pendingInitialDate = null;
            settingSlot = false;
            return;
        }

        datePicker.setSlot(slot, pendingInitialDate);

        if (!datePicker.isDateSelectable(pendingInitialDate)) {
            showUnavailableSelection("La data originale non è più selezionabile. " + "Scegli una nuova data.");
            pendingInitialDate = null;
        } else {
            initialDate = pendingInitialDate;
        }

        settingSlot = false;
        loadUnavailableDates();
    }

    /** Segnala una selezione originale non più disponibile. */
    private void showUnavailableSelection(String message) {
        unavailableSelectionsWarning.add(new Label(message));
        unavailableSelectionsWarning.setVisible(true);
    }

    /** Memorizza i valori iniziali rispetto ai quali rilevare le modifiche. */
    private void rememberInitialValues() {
        initialSlot = getTimeSlot();
        initialDate = getLessonDate();
        initialInterests = skillNames(getInterestedSkills());
    }

    /**
     * Aggiunge, in fondo al modulo, un FieldSection con gli errori che lo riguardano
     * @param field  il campo da aggiungere
     * @param errors gli errori da mostrare nel campo
     */
    void addField(FieldSection field, ExchangeRequestError... errors) {
        for (ExchangeRequestError error : errors) {
            extraFields.put(error, field);
        }
        container.add(field);
    }

    /**
     * Aggiunge in fondo al modulo gli errori generali e i pulsanti della pagina.
     * @param actions i pulsanti
     */
    void addActions(FlowPanel actions) {
        container.add(generalErrors);
        container.add(failure);
        container.add(actions);
    }

    TimeSlot getTimeSlot() {
        return slotSelector.getSelected();
    }

    String getLessonDate() {
        return datePicker.getLessonDate();
    }

    List<Tag> getInterestedSkills() {
        return interestPicker.getValue();
    }

    /**
     * Mostra gli errori nei rispettivi campi, al posto di quelli già mostrati; senza errori toglie quelli mostrati.
     * <p>Una data rifiutata dal server perché occupata o già iniziata non è più selezionabile.</p>
     */
    void showErrors(List<ExchangeRequestError> errors) {
        String date = datePicker.getLessonDate();
        if (date != null && (errors.contains(ExchangeRequestError.DATE_OCCUPIED) || errors.contains(ExchangeRequestError.LESSON_ALREADY_STARTED))) {
            datePicker.addUnavailableDates(List.of(date));
        }
        formErrors.show(errors);
    }

    /**
     * Mostra o nasconde l'errore imprevisto dell'operazione.
     * @param shown {@code true} per mostrarlo
     */
    void showFailure(boolean shown) {
        failure.setShown(shown);
    }

    /** Indica se l'utente ha modificato i valori iniziali del modulo. */
    boolean hasPendingChanges() {
        String currentDate = pendingInitialDate != null ? pendingInitialDate : getLessonDate();

        return !Objects.equals(initialSlot, getTimeSlot()) || !Objects.equals(initialDate, currentDate) || !initialInterests.equals(skillNames(getInterestedSkills()));
    }

    private Set<String> skillNames(List<Tag> skills) {
        Set<String> names = new HashSet<>();

        for (Tag skill : skills) {
            names.add(TagValidator.key(skill.getName()));
        }

        return names;
    }

    /** Rende il modulo non modificabile mentre la richiesta è in corso. */
    void setBusy(boolean busy) {
        container.setStyleName("exchange-sending", busy);
    }

    private FieldSection fieldOf(ExchangeRequestError error) {
        FieldSection extra = extraFields.get(error);

        if (extra != null) {
            return extra;
        }

        return switch (error) {
            case TIME_SLOT_MISSING, TIME_SLOT_NOT_AVAILABLE -> slotField;

            case INVALID_LESSON_DATE, LESSON_ALREADY_STARTED, DATE_OCCUPIED -> dateField;

            case INTEREST_SKILLS_MISSING, INTEREST_SKILL_NOT_AVAILABLE -> interestField;

            case NO_COMPATIBLE_SKILLS, MESSAGE_MISSING, INVALID_REQUEST, ADVERT_NOT_AVAILABLE, OPEN_REQUEST_EXISTS,
                 REQUEST_REJECTED, REQUEST_NOT_AVAILABLE, REQUEST_NOT_EDITABLE, REQUEST_INVALIDATED,
                 TEACHER_BUSY, STUDENT_BUSY -> null;
        };
    }

    /** Rimuove la data scelta e prepara il selettore alla nuova fascia. */
    private void onSlotSelected(TimeSlot slot) {
        availabilityRequest++;
        verifiedSelectedDate = null;
        pendingInitialDate = null;

        retryAvailabilityButton.setVisible(false);

        slotField.clearErrors();
        dateField.clearErrors();
        dateField.setHint(slot == null ? DATE_HINT_NO_SLOT : DATE_HINT);

        settingSlot = true;
        datePicker.setSlot(slot);
        settingSlot = false;

        onLessonChanged();
        loadUnavailableDates();
    }

    /** Chiede al server le date occupate dall'insegnante nel periodo mostrato. */
    private void loadUnavailableDates() {
        if (navigationId != App.getNavigationRequest()) {
            return;
        }

        int request = ++availabilityRequest;
        retryAvailabilityButton.setVisible(false);

        TimeSlot slot = slotSelector.getSelected();
        String from = datePicker.getFirstVisibleDate();
        String to = datePicker.getLastVisibleDate();

        if (slot == null || from == null || to == null) {
            return;
        }

        datePicker.setAvailabilityVerified(false);
        dateField.setHint(DATE_HINT_LOADING);

        service.findOccupiedDates(advert.getId(), slot, from, to, new AppCallback<>() {

            @Override
            protected boolean isOutdated() {
                return super.isOutdated() || navigationId != App.getNavigationRequest() || request != availabilityRequest || !Objects.equals(slot, slotSelector.getSelected());
            }

            @Override
            public void onSuccess(List<String> occupiedDates) {
                if (isOutdated()) {
                    return;
                }

                if (Objects.equals(initialSlot, slot) && initialDate != null && occupiedDates.contains(initialDate)) {

                    pendingInitialDate = null;

                    showUnavailableSelection("La data originale non è più disponibile: " + initialDate);

                    initialDate = null;
                }

                datePicker.addUnavailableDates(occupiedDates);
                datePicker.setAvailabilityVerified(true);
                dateField.setHint(DATE_HINT);

                if (pendingInitialDate != null && pendingInitialDate.compareTo(from) >= 0 && pendingInitialDate.compareTo(to) <= 0) {

                    String date = pendingInitialDate;
                    pendingInitialDate = null;

                    if (datePicker.selectDate(date)) {
                        initialDate = getLessonDate();
                    } else {
                        initialDate = null;

                        showUnavailableSelection("La data originale non è più disponibile: " + date);
                    }
                }
            }

            @Override
            protected void onError(Throwable caught) {
                dateField.setHint(DATE_HINT_FAILED);
                retryAvailabilityButton.setVisible(true);
            }
        });
    }

    /** Indica se la data selezionata è stata verificata. */
    boolean isAvailabilityVerified() {
        return verifiedSelectedDate != null && Objects.equals(verifiedSelectedDate, getLessonDate());
    }

    /** Segnala le eventuali sovrapposizioni con gli impegni dell'utente. */
    private void onLessonChanged() {
        if (navigationId != App.getNavigationRequest()) {
            return;
        }

        int request = ++overlapRequest;

        overlapWarning.setVisible(false);

        TimeSlot slot = slotSelector.getSelected();
        String date = datePicker.getLessonDate();

        if (slot == null || date == null) {
            return;
        }

        service.findOverlaps(slot, date, new AppCallback<>() {

            @Override
            protected boolean isOutdated() {
                return super.isOutdated() || navigationId != App.getNavigationRequest() || request != overlapRequest;
            }

            @Override
            public void onSuccess(List<ExchangeRequest> overlaps) {
                if (!isOutdated()) {
                    showOverlaps(overlaps);
                }
            }

            @Override
            protected void onError(Throwable caught) {
                // L'avviso delle sovrapposizioni è solo informativo.
            }
        });
    }

    /** Mostra l'avviso con le lezioni già accettate dell'utente che si sovrappongono a quella scelta. */
    private void showOverlaps(List<ExchangeRequest> overlaps) {
        if (overlaps.isEmpty()) {
            return; // l'avviso è già nascosto da onLessonChanged
        }
        overlapWarning.clear();
        overlapWarning.add(new Label("La lezione si sovrappone a un tuo scambio già accettato:"));
        for (ExchangeRequest overlap : overlaps) {
            overlapWarning.add(new Label("• " + LessonDates.toText(overlap.getLesson())));
        }
        overlapWarning.add(new Label("Puoi comunque confermare la richiesta."));
        overlapWarning.setVisible(true);
    }
}
