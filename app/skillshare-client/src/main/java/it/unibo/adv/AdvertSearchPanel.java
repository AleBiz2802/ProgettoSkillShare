package it.unibo.adv;

import com.google.gwt.user.client.ui.*;
import it.unibo.skill.TagSection;
import it.unibo.skill.Tag;
import it.unibo.skill.TagValidator;
import it.unibo.skill.TagCatalog;

import java.util.ArrayList;
import java.util.List;

public final class AdvertSearchPanel extends Composite {

    private final TextBox titleInput = new TextBox();

    private final ListBox dayInput = new ListBox();
    private final TextBox startTimeInput = createTimeInput("Ora di inizio");
    private final TextBox endTimeInput = createTimeInput("Ora di fine");

    private final CheckBox endOfDayInput = new CheckBox("Fino a mezzanotte (24:00)");

    private final Label timeError = new Label();
    private final TagCatalog tagCatalog = new TagCatalog();

    private final TagSection taughtPicker = new TagSection(true, tagCatalog);
    private final TagSection requestedPicker = new TagSection(true, tagCatalog);
    private final CheckBox compatibleInput = new CheckBox("Compatibili con il mio profilo");
    private final Label catalogMessage = new Label();
    private final FlowPanel requestedManualPanel = new FlowPanel();
    private final Button requestedClearButton = clearButton("Azzera", "Azzera controprestazioni richieste", () -> requestedPicker.setValue(null, true));
    private final FlowPanel profileTagsPanel = new FlowPanel();
    private final List<Tag> profileTags = new ArrayList<>();
    private final List<Tag> compatibleProfileTags = new ArrayList<>();
    private final FlowPanel header = new FlowPanel();

    public AdvertSearchPanel(List<Tag> userTags) {
        // Copia le competenze dell'utente autenticato
        if (userTags != null) {
            for (Tag tag : userTags) {
                if (tag != null && tag.getName() != null) {
                    profileTags.add(new Tag(tag.getName()));
                }
            }
        }

        // Costruisce il pannello grafico
        FlowPanel panel = new FlowPanel();
        panel.setStyleName("advert-search-panel");
        panel.addStyleName("filter-panel");

        header.setStyleName("advert-search-header");

        Label heading = new Label("Ricerca annunci");
        heading.setStyleName("advert-search-heading");
        header.add(heading);

        panel.add(header);

        // Controlli della #195
        panel.add(createTitleSection());
        panel.add(createDaySection());
        panel.add(createTimeSection());

        // Controlli della #196
        panel.add(createTaughtSection());
        panel.add(createRequestedSection());

        // Stato del catalogo delle competenze
        catalogMessage.setStyleName("advert-search-catalog-message");
        catalogMessage.setText("Caricamento competenze...");
        panel.add(catalogMessage);

        taughtPicker.setOnRemoveRequested(taughtPicker::remove);
        requestedPicker.setOnRemoveRequested(requestedPicker::remove);

        taughtPicker.setPlaceholder("Cerca una competenza...");
        requestedPicker.setPlaceholder("Cerca una controprestazione...");

        initWidget(panel);
    }

    /**
     * Crea un campo per inserire l'orario tramite i controlli nativi del browser.
     * @param label descrizione accessibile del campo
     * @return campo di inserimento dell'orario
     */
    private static TextBox createTimeInput(String label) {
        TextBox input = new TextBox();

        input.getElement().setAttribute("type", "time");
        input.getElement().setAttribute("step", "60");
        input.getElement().setAttribute("aria-label", label);

        return input;
    }

    public void setSearchActions(FlowPanel searchActions) {
        header.add(searchActions);
    }

    private FlowPanel createRequestedSection() {
        FlowPanel section = new FlowPanel();
        section.setStyleName("advert-search-section");

        FlowPanel heading = new FlowPanel();
        heading.setStyleName("advert-search-section-heading");

        Label label = new Label("Controprestazioni richieste");
        label.setStyleName("advert-search-label");
        heading.add(label);

        requestedClearButton.addStyleName("advert-search-clear-text");
        heading.add(requestedClearButton);

        section.add(heading);

        requestedManualPanel.setStyleName("advert-search-requested-manual");

        requestedPicker.addStyleName("advert-search-tag-picker");
        requestedManualPanel.add(requestedPicker);

        section.add(requestedManualPanel);

        // Riquadro dedicato alla compatibilità
        FlowPanel compatibilityBox = new FlowPanel();
        compatibilityBox.setStyleName("advert-search-compatibility-box");

        // Opzione di compatibilità con il profilo
        compatibleInput.setStyleName("advert-search-compatible");
        compatibleInput.setEnabled(false);

        compatibilityBox.add(compatibleInput);

        // Spiegazione della modalità
        Label description = new Label("Mostra gli annunci che richiedono competenze che possiedi.");
        description.setStyleName("advert-search-compatibility-description");
        compatibilityBox.add(description);

        // Competenze effettivamente presenti nel catalogo
        profileTagsPanel.setStyleName("advert-search-profile-tags");
        profileTagsPanel.setVisible(false);
        compatibilityBox.add(profileTagsPanel);

        // Aggiorna l'interfaccia quando cambia la modalità
        compatibleInput.addValueChangeHandler(event -> {
            updateCompatibilityMode();
        });

        section.add(compatibilityBox);

        return section;
    }

    private void updateProfileTags() {
        profileTagsPanel.clear();

        for (Tag tag : compatibleProfileTags) {
            Label tagLabel = new Label(tag.getName());
            tagLabel.setStyleName("advert-search-profile-tag");
            profileTagsPanel.add(tagLabel);
        }
    }

    /**
     * Mostra o nasconde la selezione manuale in base alla modalità di compatibilità.
     */
    private void updateCompatibilityMode() {
        boolean compatible = compatibleInput.isEnabled() && Boolean.TRUE.equals(compatibleInput.getValue());

        requestedManualPanel.setVisible(!compatible);
        profileTagsPanel.setVisible(compatible);
        requestedClearButton.setVisible(!compatible);
    }

    private static Button clearButton(String text, String accessibleName, Runnable action) {
        Button button = new Button(text);

        button.setStyleName("advert-search-clear");
        button.setTitle(accessibleName);

        button.getElement().setAttribute("aria-label", accessibleName);

        button.addClickHandler(event -> action.run());

        return button;
    }

    private FlowPanel createTitleSection() {
        FlowPanel section = new FlowPanel();
        section.addStyleName("advert-search-section");

        Label label = new Label("Titolo");
        label.setStyleName("advert-search-label");
        section.add(label);

        titleInput.getElement().setAttribute("aria-label", "Cerca annunci per titolo");
        titleInput.getElement().setPropertyString("placeholder", "Cerca per titolo...");

        FlowPanel row = new FlowPanel();
        row.setStyleName("advert-search-field-row");

        row.add(titleInput);
        row.add(clearButton("×", "Cancella titolo", () -> titleInput.setText("")));

        section.add(row);
        return section;
    }

    private FlowPanel createDaySection() {
        FlowPanel section = new FlowPanel();
        section.addStyleName("advert-search-section");

        Label label = new Label("Giorno della settimana");
        label.setStyleName("advert-search-label");
        section.add(label);

        dayInput.getElement().setAttribute("aria-label", "Giorno della settimana");

        dayInput.addItem("Qualsiasi giorno", "");

        for (Weekday day : Weekday.values()) {
            dayInput.addItem(day.getFullName(), day.name());
        }

        FlowPanel row = new FlowPanel();
        row.setStyleName("advert-search-field-row");

        row.add(dayInput);
        row.add(clearButton("×", "Cancella giorno", () -> dayInput.setSelectedIndex(0)));

        section.add(row);
        return section;
    }

    private FlowPanel createTimeSection() {
        FlowPanel section = new FlowPanel();
        section.addStyleName("advert-search-section");

        FlowPanel heading = new FlowPanel();
        heading.setStyleName("advert-search-section-heading");

        Label label = new Label("Fascia oraria");
        label.setStyleName("advert-search-label");
        heading.add(label);

        Button reset = clearButton("Azzera", "Azzera fascia oraria", this::clearTimeInterval);
        reset.addStyleName("advert-search-clear-text");
        heading.add(reset);

        section.add(heading);

        startTimeInput.getElement().setAttribute("aria-label", "Ora di inizio");
        endTimeInput.getElement().setAttribute("aria-label", "Ora di fine");

        FlowPanel times = new FlowPanel();
        times.setStyleName("advert-search-time-grid");

        times.add(new Label("Dalle"));
        times.add(startTimeInput);
        times.add(new Label("Alle"));
        times.add(endTimeInput);

        endOfDayInput.setStyleName("advert-search-end-of-day");
        times.add(endOfDayInput);

        endOfDayInput.addValueChangeHandler(event -> {
            boolean endOfDay = Boolean.TRUE.equals(event.getValue());

            if (endOfDay) {
                endTimeInput.setText("");
            }

            endTimeInput.setEnabled(!endOfDay);
            validateTimeInterval();
        });

        section.add(times);

        timeError.addStyleName("advert-search-error");
        timeError.setVisible(false);
        section.add(timeError);

        startTimeInput.addChangeHandler(event -> validateTimeInterval());
        endTimeInput.addChangeHandler(event -> validateTimeInterval());

        return section;
    }

    private FlowPanel createTaughtSection() {
        FlowPanel section = new FlowPanel();
        section.setStyleName("advert-search-section");

        FlowPanel heading = new FlowPanel();
        heading.setStyleName("advert-search-section-heading");

        Label label = new Label("Competenze insegnate");
        label.setStyleName("advert-search-label");
        heading.add(label);

        Button clearButton = clearButton("Azzera", "Azzera competenze insegnate", () -> taughtPicker.setValue(null, true));

        clearButton.addStyleName("advert-search-clear-text");
        heading.add(clearButton);

        section.add(heading);

        taughtPicker.addStyleName("advert-search-tag-picker");
        section.add(taughtPicker);

        return section;
    }

    /**
     * Converte un orario HH:mm nel numero di minuti dalla mezzanotte.
     * @param input campo contenente l'orario
     * @return minuti dalla mezzanotte, oppure null se il campo è vuoto o non valido
     */
    private static Integer readMinute(TextBox input) {
        String value = input.getText();

        if (value == null || !value.matches("([01][0-9]|2[0-3]):[0-5][0-9]")) {
            return null;
        }

        return Integer.parseInt(value.substring(0, 2)) * 60 + Integer.parseInt(value.substring(3, 5));
    }

    /**
     * Azzera la fascia oraria e ripristina i campi di inserimento.
     */
    private void clearTimeInterval() {
        startTimeInput.setText("");
        endTimeInput.setText("");
        endOfDayInput.setValue(false);
        endTimeInput.setEnabled(true);
        clearTimeError();
    }

    /**
     * Controlla se la fascia oraria è completa e valida.
     */
    private boolean validateTimeInterval() {
        Integer start = getStartMinute();
        Integer end = getEndMinute();

        // Controlla che gli orari inseriti siano validi.
        if (hasInvalidTime(startTimeInput, start) || (endTimeInput.isEnabled() && hasInvalidTime(endTimeInput, end))) {
            showTimeError("Inserisci un orario valido in ore e minuti");
            return false;
        }

        /** Nessun intervallo selezionato: filtro inattivo. */
        if (start == null && end == null) {
            clearTimeError();
            return true;
        }

        // Un solo estremo selezionato.
        if (start == null || end == null) {
            showTimeError("Seleziona sia l'ora di inizio sia quella di fine");
            return false;
        }

        // L'inizio deve precedere la fine.
        if (start >= end) {
            showTimeError("L'ora di fine deve essere successiva all'ora di inizio");
            return false;
        }

        clearTimeError();
        return true;
    }

    /**
     * Verifica se un campo contiene un orario non valido o incompleto.
     */
    private static boolean hasInvalidTime(TextBox input, Integer minute) {
        return hasBadInput(input.getElement()) || (minute == null && !input.getText().isEmpty());
    }

    /**
     * Controlla se il browser segnala un valore orario non valido.
     */
    private static native boolean hasBadInput(com.google.gwt.dom.client.Element input) /*-{
    return !!(input.validity && input.validity.badInput);
    }-*/;

    private void showTimeError(String message) {
        timeError.setText(message);
        timeError.setVisible(true);
    }

    private void clearTimeError() {
        timeError.setText("");
        timeError.setVisible(false);
    }

    /**
     * Mostra il caricamento del catalogo.
     */
    public void showCatalogLoading() {
        catalogMessage.setText("Caricamento competenze...");
        catalogMessage.setVisible(true);
    }

    /**
     * Gestisce un errore nel caricamento del catalogo.
     */
    public void showCatalogError() {
        catalogMessage.setText("Impossibile caricare le competenze.");
        catalogMessage.setVisible(true);

        /** Nessun tag può essere selezionato senza catalogo. */
        tagCatalog.setCatalog(null);

        taughtPicker.setValue(null, false);
        requestedPicker.setValue(null, false);

        compatibleProfileTags.clear();
        compatibleInput.setValue(false);
        compatibleInput.setEnabled(false);

        updateCompatibilityMode();
    }

    private List<Tag> validSelectedTags(List<Tag> selected, List<Tag> catalog) {
        List<Tag> valid = new ArrayList<>();

        for (Tag tag : selected) {
            if (tag == null || tag.getName() == null) {
                continue;
            }

            Tag existing = TagValidator.findEquivalent(catalog, tag.getName());

            if (existing != null && TagValidator.findEquivalent(valid, existing.getName()) == null) {
                valid.add(existing);
            }
        }

        return valid;
    }

    /**
     * Carica le competenze del catalogo nei due selettori e individua quelle presenti nel profilo dell'utente.
     */
    public void setCatalog(List<Tag> catalog) {
        List<Tag> options = catalog == null ? new ArrayList<>() : new ArrayList<>(catalog);

        tagCatalog.setCatalog(options);

        // Mantiene soltanto le competenze ancora presenti nel catalogo.
        taughtPicker.setValue(validSelectedTags(taughtPicker.getValue(), options), false);

        requestedPicker.setValue(validSelectedTags(requestedPicker.getValue(), options), false);

        compatibleProfileTags.clear();

        for (Tag catalogTag : options) {
            if (catalogTag == null || catalogTag.getName() == null) {
                continue;
            }

            String catalogKey = TagValidator.key(catalogTag.getName());

            for (Tag profileTag : profileTags) {
                if (catalogKey.equals(TagValidator.key(profileTag.getName()))) {
                    compatibleProfileTags.add(catalogTag);
                    break;
                }
            }
        }

        boolean available = !compatibleProfileTags.isEmpty();

        compatibleInput.setEnabled(available);

        if (!available) {
            compatibleInput.setValue(false);
        }
        updateProfileTags();
        updateCompatibilityMode();
        catalogMessage.setText(catalog == null || catalog.isEmpty() ? "Nessuna competenza disponibile" : "");
    }

    /**
     * Restituisce le controprestazioni effettive da utilizzare per filtrare gli annunci.
     */
    public List<Tag> getEffectiveRequestedTags() {
        if (Boolean.TRUE.equals(compatibleInput.getValue()) && compatibleInput.isEnabled()) {
            return new ArrayList<>(compatibleProfileTags);
        }

        return requestedPicker.getValue();
    }

    /**
     * Restituisce le competenze insegnate selezionate.
     */
    public List<Tag> getTaughtTags() {
        return taughtPicker.getValue();
    }

    public String getTitleQuery() {
        return titleInput.getText().trim();
    }

    public Weekday getDay() {
        int selectedIndex = dayInput.getSelectedIndex();

        if (selectedIndex <= 0) {
            return null;
        }

        return Weekday.valueOf(dayInput.getValue(selectedIndex));
    }

    public Integer getStartMinute() {
        return readMinute(startTimeInput);
    }

    public Integer getEndMinute() {
        if (Boolean.TRUE.equals(endOfDayInput.getValue())) {
            return AdvValidator.MINUTES_PER_DAY;
        }

        return readMinute(endTimeInput);
    }

    public boolean isValid() {
        return validateTimeInterval();
    }

    /**
     * Costruisce i criteri di ricerca usando i valori attualmente selezionati.
     */
    public AdvertSearchCriteria getCriteria() {
        if (!isValid()) {
            throw new IllegalStateException("La fascia oraria non è valida");
        }

        return new AdvertSearchCriteria(getTitleQuery(), getTaughtTags(), getEffectiveRequestedTags(), getDay(), getStartMinute(), getEndMinute());
    }

    /**
     * Azzera tutti i criteri di ricerca.
     */
    public void clear() {
        titleInput.setText("");
        dayInput.setSelectedIndex(0);

        clearTimeInterval();

        taughtPicker.setValue(null, true);
        requestedPicker.setValue(null, true);

        compatibleInput.setValue(false);
        updateCompatibilityMode();
    }
}
