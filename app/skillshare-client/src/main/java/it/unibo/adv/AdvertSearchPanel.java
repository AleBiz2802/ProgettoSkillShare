package it.unibo.adv;

import com.google.gwt.user.client.ui.*;

public final class AdvertSearchPanel extends Composite {

    private final TextBox titleInput = new TextBox();

    private final ListBox dayInput = new ListBox();
    private final ListBox startTimeInput = new ListBox();
    private final ListBox endTimeInput = new ListBox();

    private final Label timeError = new Label();

    public AdvertSearchPanel() {
        FlowPanel panel = new FlowPanel();
        panel.addStyleName("advert-search-panel");

        // Titolo del pannello
        Label heading = new Label("Ricerca annunci");
        heading.addStyleName("advert-search-heading");
        panel.add(heading);

        // Campo di ricerca per titolo
        panel.add(createTitleSection());

        // Selezione del giorno
        panel.add(createDaySection());

        // Selezione della fascia oraria
        panel.add(createTimeSection());

        initWidget(panel);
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

    // GETTER UTILIZZATI DALL'INTEGRAZIONE SUCCESSIVA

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
     * Azzera tutti i criteri di ricerca.
     */
    public void clear() {
        titleInput.setText("");
        dayInput.setSelectedIndex(0);
        startTimeInput.setSelectedIndex(0);
        endTimeInput.setSelectedIndex(0);

        clearTimeError();
    }
}
