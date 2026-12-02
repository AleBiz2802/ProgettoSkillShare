package it.unibo.review;

import com.google.gwt.user.client.rpc.AsyncCallback;

public interface ReviewServiceAsync {
    void saveReview (Review review, AsyncCallback<Review> callback);
    
}
