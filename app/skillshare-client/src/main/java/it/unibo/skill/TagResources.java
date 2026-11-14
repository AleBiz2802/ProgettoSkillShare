package it.unibo.skill;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/** Risorse dei widget dei tag */
interface TagResources extends ClientBundle {
    TagResources INSTANCE = GWT.create(TagResources.class);

    /** @return il foglio di stile dei tag, da iniettare con {@link com.google.gwt.dom.client.StyleInjector} */
    @Source("tag.css")
    TextResource css();
}
