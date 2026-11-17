
package it.unibo.adv;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/**
 * Risorse stilistiche della pagina I miei annunci.
 */
interface MyAdvsResources extends ClientBundle {

    MyAdvsResources INSTANCE = GWT.create(MyAdvsResources.class);

    @Source("myadvs.css")
    TextResource css();
}
