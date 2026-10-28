package it.unibo.announcement;

import java.util.List;

import com.google.gwt.user.client.rpc.AsyncCallback;

public interface AnnouncementServiceAsync {
     void getMieiAnnunci(
            AsyncCallback<List<Annuncio>> callback
    );
}
