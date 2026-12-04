package it.unibo.author;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/** Risorse grafiche del profilo pubblico dell'autore. */
public interface AuthorResources extends ClientBundle {

    AuthorResources INSTANCE = GWT.create(AuthorResources.class);

    @Source("author.css")
    TextResource css();
}