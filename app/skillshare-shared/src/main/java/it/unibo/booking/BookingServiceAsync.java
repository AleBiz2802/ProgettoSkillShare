package it.unibo.booking;

import java.util.List;

import com.google.gwt.user.client.rpc.AsyncCallback;

import it.unibo.profile.AuthException;

public interface BookingServiceAsync {

    /** {@link BookingService#getAllBookings()} */
    void getAllBookings(String email,AsyncCallback<List<Booking>> callback) throws AuthException;

    /** {@link BookingService#getChatContacts()} */
    void getChatContacts(AsyncCallback<List<String>> callback);
    
}
