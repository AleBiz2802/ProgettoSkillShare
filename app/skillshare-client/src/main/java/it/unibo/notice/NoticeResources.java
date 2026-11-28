package it.unibo.notice;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/** Risorse stilistiche dei riquadri di messaggio */
interface NoticeResources extends ClientBundle {
    NoticeResources INSTANCE = GWT.create(NoticeResources.class);

    @Source("notice.css")
    TextResource css();
}
