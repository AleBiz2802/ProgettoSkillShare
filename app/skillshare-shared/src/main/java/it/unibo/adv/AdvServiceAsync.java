package it.unibo.adv;

import com.google.gwt.user.client.rpc.AsyncCallback;

import java.util.List;

public interface AdvServiceAsync {
    /** {@link AdvService#publish(Advert)} */
    void publish(Advert adv, AsyncCallback<Advert> callback);

    /** {@link AdvService#getMyAdvs()} */
    void getMyAdvs(AsyncCallback<List<Advert>> callback);

    /** {@link AdvService#removeAdvert(String)} ()} */
    void removeAdvert(String advId,AsyncCallback callback);
}
