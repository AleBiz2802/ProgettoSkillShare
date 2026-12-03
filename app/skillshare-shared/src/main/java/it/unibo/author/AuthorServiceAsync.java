package it.unibo.author;

import java.util.List;

import com.google.gwt.user.client.rpc.AsyncCallback;

import it.unibo.exchange.ExchangeHistoryEvent;


public interface AuthorServiceAsync {
    /** {@link AuthorService#getAuthorInfo()} */
    void getAuthorInfo(String username,AsyncCallback<AuthorProfile> callback);

    /** {@link AuthorService#getExchangeHistory()} */
    void getExchangeHistory(String username,AsyncCallback<List<ExchangeHistoryEvent>> callback);
    
}
