package it.unibo.exchange;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

public interface ReceivedRequestsResources extends ClientBundle {

    ReceivedRequestsResources INSTANCE = GWT.create(ReceivedRequestsResources.class);

    @Source("received-requests.css")
    TextResource css();
}