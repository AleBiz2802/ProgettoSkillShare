package it.unibo.skill;

import com.google.gwt.user.client.rpc.AsyncCallback;

import java.util.List;

public interface TagServiceAsync {

    /** @see TagService#suggest(String, List) */
    void suggest(String text, List<Tag> excludedTags, AsyncCallback<List<Tag>> callback);

    /** @see TagService#listTags() */
    void listTags(AsyncCallback<List<Tag>> callback);
}
