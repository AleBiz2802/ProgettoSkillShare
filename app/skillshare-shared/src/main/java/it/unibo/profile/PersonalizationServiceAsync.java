package it.unibo.profile;

import com.google.gwt.user.client.rpc.AsyncCallback;

import java.util.List;

import it.unibo.skill.Tag;

public interface PersonalizationServiceAsync {

    void updateProfile(String bio, List<Tag> tags, AsyncCallback<Utente> callback);

    void removePhoto(AsyncCallback<Utente> callback);

    void getAdvertsUsingTag(Tag tag, AsyncCallback<List<String>> callback);
}