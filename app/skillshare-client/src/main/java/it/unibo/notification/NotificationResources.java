package it.unibo.notification;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/** Risorse grafiche del sistema di notifiche. */
public interface NotificationResources extends ClientBundle {

    NotificationResources INSTANCE =
        GWT.create(NotificationResources.class);

    @Source("notification.css")
    TextResource css();

    @Source("bell.svg")
    TextResource bellIcon();
}