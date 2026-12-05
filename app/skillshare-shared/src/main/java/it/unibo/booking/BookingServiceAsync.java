package it.unibo.booking;

import java.util.List;

import com.google.gwt.user.client.rpc.AsyncCallback;


public interface BookingServiceAsync {

    /** {@link BookingService#getAllBookings()} */
    void getAllBookings(AsyncCallback<List<Booking>> callback);

    /** {@link BookingService#getChatContacts()} */
    void getChatContacts(AsyncCallback<List<String>> callback);
    
}
