package it.unibo.author;

import com.google.gwt.user.client.rpc.AsyncCallback;


public interface AuthorServiceAsync {
    /** {@link AuthorService#getAuthorInfo()} */
    void getAuthorInfo(String username,AsyncCallback<AuthorProfile> callback);
    
}
