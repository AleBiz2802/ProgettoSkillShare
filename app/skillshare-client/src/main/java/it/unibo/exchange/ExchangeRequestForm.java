package it.unibo.exchange;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import it.unibo.App;
import it.unibo.adv.Advert;
import it.unibo.adv.TimeSlot;
import it.unibo.adv.calendar.TimeSlotSelector;
import it.unibo.form.ErrorList;
import it.unibo.form.FieldSection;
import it.unibo.form.FormErrors;
import it.unibo.profile.User;
import it.unibo.skill.Tag;
import it.unibo.skill.TagChips;
import it.unibo.skill.TagPicker;
import it.unibo.skill.TagValidator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Campi di una richiesta di scambio relativa a un annuncio: fascia oraria, data, competenze di interesse e competenze
 * offerte.
 * <p>
 * Componente condiviso dalla richiesta di scambio e dalla sua modifica, come {@code AdvForm} per gli annunci: chi lo
 * usa aggiunge i propri campi con {@link #addField(FieldSection, ExchangeRequestError...)} e i pulsanti con
 * {@link #addActions(FlowPanel)}.
 * </p>
 * <ul>
 *     <li>fascia: una tra quelle dell'annuncio, scelta sul calendario settimanale;</li>
 *     <li>data: selezionabile solo nel giorno della fascia, se la lezione non è iniziata e l'insegnante non è occupato;</li>
 *     <li>competenze di interesse: tra quelle insegnate nell'annuncio, all'apertura tutte selezionate;</li>
 *     <li>competenze offerte: quelle dell'utente comprese nella controprestazione, in sola lettura.</li>
 * </ul>
 * <p>Le sovrapposizioni con gli impegni dell'utente sono segnalate senza impedire l'invio.</p>
 */
class ExchangeRequestForm extends Composite {
    private static final String DATE_HINT_NO_SLOT = "Scegli prima una fascia oraria";
    private static final String DATE_HINT = "Seleziona uno dei giorni disponibili";
    private static final String DATE_HINT_FAILED = "Impossibile verificare le date occupate dall'insegnante: il controllo sarà fatto all'invio.";

    static {
        StyleInjector.inject(ExchangeResources.INSTANCE.css().getText());
    }

    private final ExchangeRequestServiceAsync service = GWT.create(ExchangeRequestService.class);
    private final Advert advert;
    private final List<Tag> offeredSkills;
    private final List<Tag> initialInterests;
    private final TimeSlotSelector slotSelector = new TimeSlotSelector();
    private final LessonDatePicker datePicker = new LessonDatePicker();
    private final TagPicker interestPicker = new TagPicker();
    private final FlowPanel overlapWarning = new FlowPanel();
    private final FieldSection slotField;
    private final FieldSection dateField;
    private final FieldSection interestField;
    private final FieldSection offeredField;
    private final ErrorList generalErrors = new ErrorList();
    private final FormErrors<ExchangeRequestError> formErrors;
    /** Campi aggiunti da chi usa il modulo, per gli errori che li riguardano */
    private final Map<ExchangeRequestError,FieldSection> extraFields = new HashMap<>();
    private final FlowPanel container = new FlowPanel();
    /** Serve a ignorare le risposte alle sovrapposizioni superate da una nuova scelta */
    private int overlapRequest;

    /**
     * Costruisce il modulo per un annuncio.
     * @param user   utente che invia la richiesta, di cui si mostrano le competenze compatibili
     * @param advert annuncio per cui si invia la richiesta
     */
    ExchangeRequestForm(User user, Advert advert) {
        this.advert = advert;
        this.offeredSkills = compatibleSkills(user, advert);

        slotSelector.setValue(advert.getAvailability());
        interestPicker.setOptions(advert.getTaughtSkills());
        interestPicker.setValue(advert.getTaughtSkills(), false); // all'apertura sono tutte selezionate
        initialInterests = interestPicker.getValue();
        TagChips offeredChips = new TagChips(offeredSkills);

        slotField = new FieldSection("Fascia oraria", slotSelector, "Seleziona una delle fasce di disponibilità");
        dateField = new FieldSection("Data della lezione", datePicker, DATE_HINT_NO_SLOT);
        interestField = new FieldSection("Competenze di interesse", interestPicker, "Deseleziona quelle che non ti interessano.");
        offeredField = new FieldSection("Competenze offerte", offeredChips, "Sono le tue competenze comprese nella controprestazione di questo annuncio");
        formErrors = new FormErrors<>(generalErrors, this::fieldOf, ExchangeRequestError::getMessage);

        overlapWarning.setStyleName("form-warning");
        overlapWarning.setVisible(false);

        slotSelector.addSelectionHandler(event -> onSlotSelected(event.getSelectedItem()));
        datePicker.addValueChangeHandler(event -> {
            dateField.clearErrors();
            onLessonChanged();
        });
        datePicker.addShowRangeHandler(event -> loadUnavailableDates());
        interestPicker.addValueChangeHandler(event -> interestField.clearErrors());

        FlowPanel lessonRow = new FlowPanel(); // fascia e data, affiancate se c'è spazio
        lessonRow.setStyleName("exchange-lesson-row");
        lessonRow.add(slotField);
        lessonRow.add(dateField);
        FlowPanel lesson = new FlowPanel();
        lesson.setStyleName("exchange-lesson");
        lesson.add(lessonRow);
        container.add(lesson);
        container.add(overlapWarning);
        container.add(interestField);
        container.add(offeredField);
        initWidget(container);

        if (offeredSkills.isEmpty()) {
            formErrors.show(List.of(ExchangeRequestError.NO_COMPATIBLE_SKILLS));
        }
    }

    /** @return le competenze dell'utente comprese nella controprestazione dell'annuncio, con i nomi del profilo */
    private static List<Tag> compatibleSkills(User user, Advert advert) {
        List<Tag> compatible = new ArrayList<>();
        for (Tag skill : user.getTag()) {
            if (TagValidator.findEquivalent(advert.getRequestedSkills(), skill.getName()) != null) {
                compatible.add(skill);
            }
        }
        return compatible;
    }

    /**
     * Aggiunge un campo in fondo al modulo.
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
        container.add(actions);
    }

    /**
     * @return {@code true} se l'utente ha competenze compatibili con la controprestazione, senza le quali non può
     * inviare la richiesta
     */
    boolean canSend() {
        return !offeredSkills.isEmpty();
    }

    /**
     * Raccoglie i valori inseriti dall'utente; identificativo, studente, insegnante, competenze offerte e stato li
     * assegna il server.
     */
    ExchangeRequest buildRequest() {
        ExchangeRequest request = new ExchangeRequest();
        request.setAdvertId(advert.getId());
        request.setTimeSlot(slotSelector.getSelected());
        request.setLessonDate(datePicker.getLessonDate());
        request.setInterestedSkills(interestPicker.getValue());
        return request;
    }

    /**
     * Verifica la richiesta con le regole condivise con il server.
     * @return gli errori riscontrati, vuoto se la richiesta è conforme
     */
    List<ExchangeRequestError> validate(ExchangeRequest request) {
        List<ExchangeRequestError> errors = new ArrayList<>(ExchangeRequestValidator.validate(request));
        if (!canSend()) {
            errors.add(ExchangeRequestError.NO_COMPATIBLE_SKILLS);
        }
        return errors;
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

    /** Mostra un errore che non riguarda un campo. */
    void showGeneralError(String message) {
        generalErrors.show(message);
    }

    /** Indica se l'utente ha scelto qualcosa rispetto ai valori iniziali del modulo. */
    boolean hasPendingChanges() {
        return slotSelector.getSelected() != null || datePicker.getLessonDate() != null || interestPicker.getValue()
                .size() != initialInterests.size();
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
            case NO_COMPATIBLE_SKILLS -> offeredField;
            case MESSAGE_MISSING, INVALID_REQUEST, ADVERT_NOT_AVAILABLE, OPEN_REQUEST_EXISTS, REQUEST_REJECTED -> null;
        };
    }

    /** La data scelta non vale per un'altra fascia: la toglie e prepara il selettore alla nuova fascia. */
    private void onSlotSelected(TimeSlot slot) {
        slotField.clearErrors();
        dateField.clearErrors();
        dateField.setHint(DATE_HINT);
        datePicker.setSlot(slot);
        onLessonChanged();
    }

    /** Chiede al server le date occupate dall'insegnante per la fascia, nel periodo mostrato dal calendario. */
    private void loadUnavailableDates() {
        TimeSlot slot = slotSelector.getSelected();
        String from = datePicker.getFirstVisibleDate();
        String to = datePicker.getLastVisibleDate();
        if (slot == null || from == null || to == null) {
            return;
        }
        int navigationId = App.getNavigationRequest();
        service.findOccupiedDates(advert.getId(), slot, from, to, new AsyncCallback<>() {
            @Override
            public void onSuccess(List<String> occupiedDates) {
                if (navigationId != App.getNavigationRequest() || !slot.equals(slotSelector.getSelected())) {
                    return;
                }
                datePicker.addUnavailableDates(occupiedDates);
            }

            @Override
            public void onFailure(Throwable caught) {
                if (navigationId != App.getNavigationRequest() || App.redirectIfSessionExpired(caught)) {
                    return;
                }
                dateField.setHint(DATE_HINT_FAILED); // il server ricontrolla all'invio
            }
        });
    }

    /** Fascia o data sono cambiate: segnala le sovrapposizioni con gli impegni dell'utente. */
    private void onLessonChanged() {
        int request = ++overlapRequest;
        overlapWarning.setVisible(false);
        TimeSlot slot = slotSelector.getSelected();
        String date = datePicker.getLessonDate();
        if (slot == null || date == null) {
            return;
        }
        int navigationId = App.getNavigationRequest();
        service.findOverlaps(slot, date, new AsyncCallback<>() {
            @Override
            public void onSuccess(List<ExchangeRequest> overlaps) {
                if (request == overlapRequest && navigationId == App.getNavigationRequest()) {
                    showOverlaps(overlaps);
                }
            }

            @Override
            public void onFailure(Throwable caught) {
                if (navigationId == App.getNavigationRequest()) {
                    App.redirectIfSessionExpired(caught); // la sovrapposizione è solo un avviso
                }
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
        overlapWarning.add(new Label("Puoi comunque inviare la richiesta."));
        overlapWarning.setVisible(true);
    }
}
