package it.unibo.adv;

import com.google.gwt.user.client.rpc.AsyncCallback;

public interface AdvServiceAsync {
    /** {@link AdvService#addNewAdv(Advert, String)} */
    void addNewAdv(Advert advert,
                   String mailUtente,
                   AsyncCallback<Advert> callback);
}
