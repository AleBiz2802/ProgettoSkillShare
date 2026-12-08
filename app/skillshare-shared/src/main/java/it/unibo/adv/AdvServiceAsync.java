package it.unibo.adv;

import com.google.gwt.user.client.rpc.AsyncCallback;

import java.util.List;

public interface AdvServiceAsync {
    /** {@link AdvService#publish(Advert)} */
    void publish(Advert adv, AsyncCallback<Advert> callback);

    /** {@link AdvService#getMyAdvs()} */
    void getMyAdvs(AsyncCallback<List<Advert>> callback);

    /** {@link AdvService#getMyAdvert(String)} */
    void getMyAdvert(String id, AsyncCallback<Advert> callback);

    /** {@link AdvService#updateAdvert(String, Advert)} */
    void updateAdvert(String id, Advert advert, AsyncCallback<Advert> callback);

    /** {@link AdvService#previewUpdate(String, Advert)} */
    void previewUpdate(String id, Advert advert, AsyncCallback<AdvertUpdateEffects> callback);

    /** {@link AdvService#removeAdvert(String)} */
    void removeAdvert(String advId,AsyncCallback<Void> callback);

    /** {@link AdvService#getOtherUsersAdverts()} */
    void getOtherUsersAdverts(AsyncCallback<List<Advert>> callback);

    /** {@link AdvService#getOtherUsersAdvert(String)} */
    void getOtherUsersAdvert(String id, AsyncCallback<Advert> callback);

    /** {@link AdvService#retrieveAuthorsAdverts(String)} */
    void retrieveAuthorsAdverts(String author, AsyncCallback<List<Advert>> callback);

}
