package it.unibo.booking;

import com.google.gwt.user.client.ui.*;
import it.unibo.form.FieldSection;

import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;

public class BookingFilterPanel extends Composite {

    private final FlowPanel panel = new FlowPanel();

    private final Map<BookingRole, CheckBox> roleInputs =
            new LinkedHashMap<>();

    private final Map<BookingStatus, CheckBox> statusInputs =
            new LinkedHashMap<>();

    private final Map<String, CheckBox> userInputs =
            new LinkedHashMap<>();

    private final Map<String, CheckBox> advertInputs =
            new LinkedHashMap<>();

    private final FlowPanel usersPanel = new FlowPanel();
    private final FlowPanel advertsPanel = new FlowPanel();

    private final TextBox startDateInput = new TextBox();
    private final TextBox endDateInput = new TextBox();

    private FieldSection createRoleSection() {

        FlowPanel roles = new FlowPanel();

        for (BookingRole role : BookingRole.values()) {

            CheckBox checkBox = new CheckBox(role.getLabel());

            roleInputs.put(role, checkBox);
            roles.add(checkBox);
        }

        return new FieldSection("Ruolo", roles);
    }

    private FieldSection createStatusSection() {

        FlowPanel statuses = new FlowPanel();

        for (BookingStatus status : BookingStatus.values()) {

            CheckBox checkBox = new CheckBox(status.getLabel());

            statusInputs.put(status, checkBox);
            statuses.add(checkBox);
        }

        return new FieldSection("Stato", statuses);
    }

    private FieldSection createDateSection() {

        FlowPanel dates = new FlowPanel();
        dates.setStyleName("booking-filter-dates");

        startDateInput.getElement().setAttribute("type", "date");
        endDateInput.getElement().setAttribute("type", "date");

        startDateInput.getElement().setAttribute("aria-label", "Data iniziale");
        endDateInput.getElement().setAttribute("aria-label", "Data finale");

        dates.add(new Label("Dal"));
        dates.add(startDateInput);

        dates.add(new Label("Al"));
        dates.add(endDateInput);

        return new FieldSection("Intervallo di date", dates);
    }

    /** Imposta gli utenti selezionabili nel filtro. */
    public void setUsers(List<String> usernames) {

        usersPanel.clear();
        userInputs.clear();

        for (String username : usernames) {

            if (userInputs.containsKey(username)) {
                continue;
            }

            CheckBox checkBox = new CheckBox(username);

            userInputs.put(username, checkBox);
            usersPanel.add(checkBox);
        }

        if (userInputs.isEmpty()) {
            usersPanel.add(new Label("Nessun utente disponibile."));
        }
    }
    /** Restituisce i valori associati alle caselle selezionate.
     * T rappresenta il campo selezionato
     */
    private <T> Set<T> getSelectedValues(Map<T, CheckBox> inputs) {

        Set<T> selectedValues = new HashSet<>();

        for (Map.Entry<T, CheckBox> entry : inputs.entrySet()) {

            if (Boolean.TRUE.equals(entry.getValue().getValue())) {
                selectedValues.add(entry.getKey());
            }
        }

        return selectedValues;
    }
    /** Per resettare le checkbox */
    private void clearSelection(Map<?, CheckBox> inputs) {

        for (CheckBox checkBox : inputs.values()) {
            checkBox.setValue(false);
        }
    }
    /** Imposta gli annunci selezionabili nel filtro. */
    public void setAdverts(List<Booking> bookings) {

        advertsPanel.clear();
        advertInputs.clear();

        for (Booking booking : bookings) {

            String advertId = booking.getAdvertId();

            if (advertInputs.containsKey(advertId)) {
                continue;
            }

            CheckBox checkBox =
                    new CheckBox(booking.getAdvertTitle());

            advertInputs.put(advertId, checkBox);
            advertsPanel.add(checkBox);
        }

        if (advertInputs.isEmpty()) {
            advertsPanel.add(new Label("Nessun annuncio disponibile."));
        }
    }

    /** Restituisce i criteri di ricerca selezionati dall'utente. */
    public BookingSearchCriteria getCriteria() {

        String startDate = startDateInput.getText();
        String endDate = endDateInput.getText();

        return new BookingSearchCriteria(
                getSelectedValues(roleInputs),
                getSelectedValues(statusInputs),
                getSelectedValues(userInputs),
                getSelectedValues(advertInputs),
                startDate.isEmpty() ? null : startDate,
                endDate.isEmpty() ? null : endDate
        );
    }

    /** Azzera tutti i criteri di ricerca. */
    public void clear() {

        clearSelection(roleInputs);
        clearSelection(statusInputs);
        clearSelection(userInputs);
        clearSelection(advertInputs);

        startDateInput.setText("");
        endDateInput.setText("");
    }

    public BookingFilterPanel() {

        panel.setStyleName("booking-filter-panel");

        Label heading = new Label("Filtri");
        heading.setStyleName("booking-filter-heading");

        usersPanel.add(new Label("Caricamento utenti..."));
        advertsPanel.add(new Label("Caricamento annunci..."));

        panel.add(heading);
        panel.add(createRoleSection());
        panel.add(createStatusSection());
        panel.add(createDateSection());

        panel.add(new FieldSection("Utenti", usersPanel));
        panel.add(new FieldSection("Annunci", advertsPanel));

        initWidget(panel);
    }
}