package it.unibo.adv;

import com.google.gwt.user.client.rpc.AsyncCallback;

public interface AdvServiceAsync {
    /** {@link AdvService#publish(Advert, String)} */
    void publish(Advert advert, String mailUtente, AsyncCallback<Advert> callback);
}
