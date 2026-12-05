package it.unibo.booking;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

public interface BookingResources extends ClientBundle{
    BookingResources INSTANCE = GWT.create(BookingResources.class);
    @Source("booking.css")
    TextResource css();
    
}
