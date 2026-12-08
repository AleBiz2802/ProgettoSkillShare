package it.unibo.booking;

import java.util.ArrayList;
import java.util.List;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.ui.AcceptsOneWidget;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;

import it.unibo.AppCallback;
import it.unibo.notice.ErrorBox;
import it.unibo.routing.Page;

public class BookingGUI implements Page {
    static {
        StyleInjector.inject(BookingResources.INSTANCE.css().getText());
    }

    private final BookingServiceAsync bookingService = GWT.create(BookingService.class);

    private final FlowPanel bookingList = new FlowPanel();

    private List<Booking> allBookings = new ArrayList<>();

    private BookingSearchCriteria criteria = BookingSearchCriteria.empty();

    private final BookingFilterPanel filterPanel = new BookingFilterPanel();

    private final FlowPanel filterErrors = new FlowPanel();

    private final Button applyButton = new Button("Cerca");

    private final Button resetButton = new Button("↺");

    private final FlowPanel contactErrors = new FlowPanel();

    private final BookingCalendar calendar = new BookingCalendar();

    private final Label weekLabel = new Label();

    private final Label monthLabel = new Label();

    /** Creare la leggenda dei ruoli per il calendario */
    private FlowPanel createCalendarLegend() {

        FlowPanel legend = new FlowPanel();
        legend.setStyleName("booking-calendar-legend");

        for (BookingRole role : BookingRole.values()) {

            FlowPanel item = new FlowPanel();
            item.setStyleName("booking-legend-item");

            Label color = new Label();
            color.setStyleName("booking-legend-color");

            color.addStyleName(role == BookingRole.STUDENT ? "booking-calendar-student" : "booking-calendar-teacher");

            Label label = new Label(role.getLabel());

            item.add(color);
            item.add(label);

            legend.add(item);
        }

        return legend;
    }

    /** Aggiorna il mese e l'intervallo della settimana visualizzata. */
    private void updateCalendarLabels() {
        monthLabel.setText(calendar.getMonthLabel());
        weekLabel.setText(calendar.getWeekLabel());
    }

    /** Crea i controlli di navigazione del calendario. */
    private FlowPanel createCalendarNavigation() {

        FlowPanel navigation = new FlowPanel();
        navigation.setStyleName("booking-calendar-navigation");

        Button previousButton = new Button("‹");
        Button nextButton = new Button("›");

        updateCalendarLabels();

        previousButton.addClickHandler(event -> {
            calendar.previousWeek();
            updateCalendarLabels();
        });

        nextButton.addClickHandler(event -> {
            calendar.nextWeek();
            updateCalendarLabels();
        });

        FlowPanel calendarHeading = new FlowPanel();

        calendarHeading.setStyleName("booking-calendar-heading");

        monthLabel.setStyleName("booking-month-label");

        calendarHeading.add(monthLabel);
        calendarHeading.add(weekLabel);

        navigation.add(previousButton);
        navigation.add(calendarHeading);
        navigation.add(nextButton);

        return navigation;
    }

    /** Abilita o disabilita le azioni dei filtri. */
    private void setFilterActionsEnabled(boolean enabled) {
        applyButton.setEnabled(enabled);
        resetButton.setEnabled(enabled);
    }

    /** Crea un pulsante per ripetere una chiamata fallita. */
    private Button createRetryButton(Runnable action) {
        Button retryButton = new Button("Riprova");
        retryButton.setStyleName("btn");
        retryButton.addClickHandler(event -> action.run());

        return retryButton;
    }

    /** Carica gli utenti disponibili per il filtraggio. */
    private void loadChatContacts() {
        contactErrors.clear();
        contactErrors.add(new Label("Caricamento utenti..."));

        bookingService.getChatContacts(new AppCallback<List<String>>() {

            @Override
            public void onSuccess(List<String> usernames) {
                if (isOutdated()) {
                    return;
                }
                contactErrors.clear();
                filterPanel.setUsers(usernames);
            }

            @Override
            public void onError(Throwable caught) {
                contactErrors.clear();
                contactErrors.add(new ErrorBox("Errore durante il caricamento degli utenti."));
                contactErrors.add(createRetryButton(() -> loadChatContacts()));
            }
        });
    }

    /** Filtra, ordina e visualizza le prenotazioni. */
    private void renderBookings() {

        bookingList.clear();
        List<Booking> filteredBookings = BookingFilter.filter(allBookings, criteria);
        calendar.setBookings(filteredBookings);

        if (allBookings.isEmpty()) {
            bookingList.add(new Label("Non hai ancora effettuato alcuna prenotazione."));
            return;
        }

        if (filteredBookings.isEmpty()) {
            bookingList.add(new Label("Nessuna prenotazione corrisponde ai filtri selezionati."));
            return;
        }

        for (Booking booking : filteredBookings) {

            BookingCard card = new BookingCard(booking);

            card.addSelectionHandler(event -> {
                Booking selected = event.getSelectedItem();

                calendar.showWeek(selected.getLessonDate());

                updateCalendarLabels();
            });

            bookingList.add(card);
        }
    }

    private void loadBookings() {
        setFilterActionsEnabled(false);
        bookingList.clear();
        bookingList.add(new Label("Caricamento prenotazioni..."));
        bookingService.getAllBookings(new AppCallback<List<Booking>>() {

            @Override
            public void onSuccess(List<Booking> bookings) {
                if (isOutdated()) {
                    return;
                }
                allBookings = new ArrayList<>(bookings);
                filterPanel.setAdverts(allBookings);
                setFilterActionsEnabled(true);
                renderBookings();
            }

            @Override
            public void onError(Throwable caught) {
                bookingList.clear();
                bookingList.add(new ErrorBox("Errore durante il caricamento delle prenotazioni."));
                bookingList.add(createRetryButton(() -> loadBookings()));
            }
        });
    }

    @Override
    public void show(AcceptsOneWidget container) {

        FlowPanel main = new FlowPanel();
        main.setStyleName("booking-page");
        Label title = new Label("Prenotazioni");
        title.setStyleName("booking-page-title");

        bookingList.setStyleName("booking-list");

        applyButton.addClickHandler(event -> {
            filterErrors.clear();
            try {
                criteria = filterPanel.getCriteria();
                renderBookings();
            } catch (IllegalArgumentException e) {
                filterErrors.add(new ErrorBox(e.getMessage()));
            }
        });

        resetButton.addClickHandler(event -> {
            filterErrors.clear();
            filterPanel.clear();
            criteria = BookingSearchCriteria.empty();
            renderBookings();
        });

        FlowPanel filterActions = new FlowPanel();
        filterActions.setStyleName("booking-filter-actions");

        applyButton.setStyleName("btn");
        applyButton.addStyleName("btn-primary");

        resetButton.setStyleName("btn booking-filter-reset");
        resetButton.setTitle("Azzera tutti i filtri");
        resetButton.getElement().setAttribute("aria-label", "Azzera tutti i filtri");

        filterActions.add(applyButton);
        filterActions.add(resetButton);

        filterPanel.setSearchActions(filterActions);

        FlowPanel calendarContainer = new FlowPanel();
        calendarContainer.setStyleName("booking-calendar-container");

        calendarContainer.add(createCalendarNavigation());
        calendarContainer.add(calendar);
        calendarContainer.add(createCalendarLegend());

        FlowPanel bookingContent = new FlowPanel();
        bookingContent.setStyleName("booking-content");

        bookingContent.add(bookingList);
        bookingContent.add(calendarContainer);

        FlowPanel sidebar = new FlowPanel();
        sidebar.setStyleName("booking-sidebar");

        sidebar.add(filterPanel);
        sidebar.add(contactErrors);
        sidebar.add(filterErrors);

        FlowPanel layout = new FlowPanel();
        layout.setStyleName("booking-layout");

        layout.add(sidebar);
        layout.add(bookingContent);

        main.add(title);
        main.add(layout);

        container.setWidget(main);

        loadBookings();
        loadChatContacts();
    }
}
