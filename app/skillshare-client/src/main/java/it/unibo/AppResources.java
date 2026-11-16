package it.unibo;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/** Risorse stilistiche globali dell'applicazione */
interface AppResources extends ClientBundle {
    AppResources INSTANCE = GWT.create(AppResources.class);

    /** @return il foglio di stile globale, da iniettare con {@link com.google.gwt.dom.client.StyleInjector} */
    @Source("skillshare.css")
    TextResource css();
}
