package it.unibo.profile;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/** Risorse stilistiche del badge dell'utente */
interface UserBadgeResources extends ClientBundle{
    UserBadgeResources INSTANCE = GWT.create(UserBadgeResources.class);

    @Source("userbadge.css")
    TextResource css();
}
