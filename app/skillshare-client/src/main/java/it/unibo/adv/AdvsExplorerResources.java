package it.unibo.adv;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/** Risorse stilistiche della pagina per la ricerca degli annunci */
interface AdvsExplorerResources extends ClientBundle {
    AdvsExplorerResources INSTANCE = GWT.create(AdvsExplorerResources.class);

    @Source("advsExplorer.css")
    TextResource css();
}
