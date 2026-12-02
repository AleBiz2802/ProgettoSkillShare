package it.unibo.review;

import java.util.List;

import com.google.gwt.user.client.rpc.AsyncCallback;

public interface ReviewServiceAsync {
    void saveReview (Review review, AsyncCallback<Review> callback);

    void getReviewStatistics(String advertId,AsyncCallback<ReviewStatistics> callback);
    
    void getReviewsByAdvert(String advertId,AsyncCallback<List<Review>> callback);
    
}
