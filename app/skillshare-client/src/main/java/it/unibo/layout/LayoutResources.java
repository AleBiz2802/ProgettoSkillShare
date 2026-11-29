package it.unibo.layout;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/** Risorse stilistiche della cornice delle pagine */
interface LayoutResources extends ClientBundle {
    LayoutResources INSTANCE = GWT.create(LayoutResources.class);

    @Source("layout.css")
    TextResource css();
}
