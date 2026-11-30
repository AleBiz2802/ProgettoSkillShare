package it.unibo.adv;

import com.google.gwt.user.client.ui.*;
import it.unibo.skill.TagSection;
import it.unibo.skill.Tag;
import it.unibo.skill.TagValidator;

import java.util.ArrayList;
import java.util.List;

public final class AdvertSearchPanel extends Composite {

    private final TextBox titleInput = new TextBox();

    private final ListBox dayInput = new ListBox();
    private final ListBox startTimeInput = new ListBox();
    private final ListBox endTimeInput = new ListBox();

    private final Label timeError = new Label();
    private final TagSection taughtPicker = new TagSection(true, true);
    private final TagSection requestedPicker = new TagSection(true, true);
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

        initWidget(panel);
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

        Button clearButton = clearButton("Azzera", "Azzera controprestazioni richieste", () -> requestedPicker.setValue(null, true));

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

        Button reset = clearButton("Azzera", "Azzera fascia oraria", () -> {
            startTimeInput.setSelectedIndex(0);
            endTimeInput.setSelectedIndex(0);
            validateTimeInterval();
        });
        reset.addStyleName("advert-search-clear-text");
        heading.add(reset);

        section.add(heading);

        startTimeInput.getElement().setAttribute("aria-label", "Ora di inizio");
        endTimeInput.getElement().setAttribute("aria-label", "Ora di fine");

        populateTimeOptions();

        FlowPanel times = new FlowPanel();
        times.setStyleName("advert-search-time-grid");

        times.add(new Label("Dalle"));
        times.add(startTimeInput);
        times.add(new Label("Alle"));
        times.add(endTimeInput);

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
     * Popola le liste degli orari con intervalli di 5 minuti. L'inizio può essere 00:00, mentre la fine può essere
     * 24:00.
     */
    private void populateTimeOptions() {
        startTimeInput.addItem("Seleziona", "");
        endTimeInput.addItem("Seleziona", "");

        for (int minute = 0; minute < AdvValidator.MINUTES_PER_DAY; minute += 5) {

            String formattedTime = formatTime(minute);
            String value = String.valueOf(minute);

            startTimeInput.addItem(formattedTime, value);

            if (minute > 0) {
                endTimeInput.addItem(formattedTime, value);
            }
        }

        endTimeInput.addItem("24:00", String.valueOf(AdvValidator.MINUTES_PER_DAY));
    }

    /**
     * Converte i minuti dalla mezzanotte nel formato HH:mm.
     */
    private String formatTime(int minutes) {
        int hours = minutes / 60;
        int remainingMinutes = minutes % 60;

        String hourText = hours < 10 ? "0" + hours : String.valueOf(hours);

        String minuteText = remainingMinutes < 10 ? "0" + remainingMinutes : String.valueOf(remainingMinutes);

        return hourText + ":" + minuteText;
    }

    /**
     * Restituisce il valore selezionato oppure null.
     */
    private Integer getSelectedMinute(ListBox listBox) {
        int selectedIndex = listBox.getSelectedIndex();

        if (selectedIndex < 0) {
            return null;
        }

        String value = listBox.getValue(selectedIndex);

        if (value == null || value.isEmpty()) {
            return null;
        }

        return Integer.valueOf(value);
    }

    /**
     * Controlla se la fascia oraria è completa e valida.
     */
    private boolean validateTimeInterval() {
        Integer start = getStartMinute();
        Integer end = getEndMinute();

        // Nessun intervallo selezionato: filtro inattivo.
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
        taughtPicker.setCatalog(null);
        requestedPicker.setCatalog(null);

        compatibleProfileTags.clear();
        compatibleInput.setValue(false);
        compatibleInput.setEnabled(false);

        updateCompatibilityMode();
    }

    /**
     * Carica le competenze del catalogo nei due selettori e individua quelle presenti nel profilo dell'utente.
     */
    public void setCatalog(List<Tag> catalog) {
        List<Tag> options = catalog == null ? new ArrayList<>() : new ArrayList<>(catalog);

        taughtPicker.setCatalog(options);
        requestedPicker.setCatalog(options);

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
        return getSelectedMinute(startTimeInput);
    }

    public Integer getEndMinute() {
        return getSelectedMinute(endTimeInput);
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

        startTimeInput.setSelectedIndex(0);
        endTimeInput.setSelectedIndex(0);
        clearTimeError();

        taughtPicker.setValue(null, true);
        requestedPicker.setValue(null, true);

        compatibleInput.setValue(false);
        updateCompatibilityMode();
    }
}
