package it.unibo.profile.edit;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/** Risorse stilistiche del modulo di personalizzazione e modifica del profilo */
interface ProfileFormResources extends ClientBundle{
    ProfileFormResources INSTANCE = GWT.create(ProfileFormResources.class);

    @Source("profileform.css")
    TextResource css();
}