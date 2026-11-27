package it.unibo.adv;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/** Risorse stilistiche della scheda di un annuncio */
interface AdvertCardResources extends ClientBundle{
    AdvertCardResources INSTANCE = GWT.create(AdvertCardResources.class);

    @Source("advertcard.css")
    TextResource css();
}
