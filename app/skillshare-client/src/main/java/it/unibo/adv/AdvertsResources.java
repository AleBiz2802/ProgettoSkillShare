package it.unibo.adv;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/** Risorse stilistiche della pagina degli annunci */
public interface AdvertsResources extends ClientBundle{
    AdvertsResources INSTANCE = GWT.create(AdvertsResources.class);

    @Source("adverts.css")
    TextResource css();
}
