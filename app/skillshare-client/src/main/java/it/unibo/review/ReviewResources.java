package it.unibo.review;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/** Risorse stilistiche della pagina delle recensioni. */
public interface ReviewResources extends ClientBundle {

    ReviewResources INSTANCE = GWT.create(ReviewResources.class);

    @Source("review.css")
    TextResource css();
}