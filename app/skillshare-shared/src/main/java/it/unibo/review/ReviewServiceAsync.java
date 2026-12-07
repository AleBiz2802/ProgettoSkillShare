package it.unibo.review;

import java.util.List;

import com.google.gwt.user.client.rpc.AsyncCallback;

import it.unibo.exchange.ExchangeRequest;

public interface ReviewServiceAsync {
    void saveReview (Review review, String exchangeRequestId, AsyncCallback<Review> callback);

    void getReviewStatistics(String advertId,AsyncCallback<ReviewStatistics> callback);
    
    void getReviewsByAdvert(String advertId,AsyncCallback<List<Review>> callback);

    void getPendingReviewRequests(AsyncCallback<List<ExchangeRequest>> callback);
    
}
