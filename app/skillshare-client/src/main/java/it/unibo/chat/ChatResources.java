package it.unibo.chat;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/** Risorse stilistiche della pagina Chat */
interface ChatResources extends ClientBundle {
    ChatResources INSTANCE = GWT.create(ChatResources.class);

    @Source("chat.css")
    TextResource css();
}
