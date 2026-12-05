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

public class BookingGUI implements Page{
    static {
        StyleInjector.inject(BookingResources.INSTANCE.css().getText());
    }

    private final BookingServiceAsync bookingService = GWT.create(BookingService.class);


    private final FlowPanel bookingList = new FlowPanel();

    private List<Booking> allBookings = new ArrayList<>();

    private BookingSearchCriteria criteria = BookingSearchCriteria.empty();

    private final BookingFilterPanel filterPanel = new BookingFilterPanel();

    private final FlowPanel filterErrors = new FlowPanel();

    private final Button applyButton =new Button("Applica filtri");

    private final Button resetButton =new Button("Azzera filtri");

    private final FlowPanel contactErrors = new FlowPanel();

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

        if (allBookings.isEmpty()) {
            bookingList.add(new Label("Non hai ancora effettuato alcuna prenotazione."));
            return;
        }

        List<Booking> filteredBookings =
                BookingFilter.filter(allBookings, criteria);

        if (filteredBookings.isEmpty()) {
            bookingList.add(new Label("Nessuna prenotazione corrisponde ai filtri selezionati."));
            return;
        }

        for (Booking booking : filteredBookings) {
            bookingList.add(new BookingCard(booking));
        }
    }

    private void loadBookings(){
        setFilterActionsEnabled(false);
        bookingList.clear();
        bookingList.add(new Label("Caricamento prenotazioni..."));
        bookingService.getAllBookings(new AppCallback<List<Booking>>() {

            @Override
            public void onSuccess(List<Booking> bookings){
                if(isOutdated()){
                    return;
                }
                allBookings = new ArrayList<>(bookings);
                filterPanel.setAdverts(allBookings);
                setFilterActionsEnabled(true);
                renderBookings();
            }

            @Override
            public void onError(Throwable caught){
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
        resetButton.setStyleName("btn");

        filterActions.add(resetButton);
        filterActions.add(applyButton);

        main.add(title);
        main.add(filterPanel);
        main.add(contactErrors);
        main.add(filterErrors);
        main.add(filterActions);
        main.add(bookingList);

        container.setWidget(main);

        loadBookings();  
        loadChatContacts();      
    }

    
}
