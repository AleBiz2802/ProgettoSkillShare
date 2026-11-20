package it.unibo.profile;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/** Risorse stilistiche vista del profilo */
interface ProfileViewResources extends ClientBundle{
    ProfileViewResources INSTANCE = GWT.create(ProfileViewResources.class);

    @Source("profileview.css")
    TextResource css();
}
