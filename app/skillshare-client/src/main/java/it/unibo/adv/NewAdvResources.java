package it.unibo.adv;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/** Risorse stilistiche del widget di inserimento annunci */
interface NewAdvResources extends ClientBundle{
    it.unibo.adv.NewAdvResources INSTANCE = GWT.create(it.unibo.adv.NewAdvResources.class);

    @Source("newadv.css")
    TextResource css();
}
