
package it.unibo.adv;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/**
 * Risorse stilistiche del modulo Nuovo annuncio.
 */
interface NewAdvResources extends ClientBundle {

    NewAdvResources INSTANCE = GWT.create(NewAdvResources.class);

    @Source("newadv.css")
    TextResource css();
}
