package it.unibo.adv.calendar;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/** Risorse stilistiche del calendario */
interface CalendarResources extends ClientBundle {
    CalendarResources INSTANCE = GWT.create(CalendarResources.class);

    @Source("calendar.css")
    TextResource css();
}
