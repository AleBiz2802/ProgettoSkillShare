package it.unibo.profile;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import it.unibo.skill.Tag;

public class User implements Serializable {
    private static final long serialVersionUID = 6529685098267757690L;
    private String email;
    private String username;
    private String bio;
    private String photo;
    private List<Tag> tagList = new ArrayList<>();
    private Boolean firstAccess = true;

    @SuppressWarnings("unused")
    public User() {
    }

    public User(String email) {
        this.email = email;
    }

    /** Getter */
    public String getEmail() {
        return email;
    }
     public String getUsername() {
        return username;
    }

    public String getBio() {
        return bio;
    }

    public String getPhoto() {
        return photo;
    }

    public Boolean getFirstAccess(){
        return firstAccess;
    }

    public List<Tag> getTag(){
        return tagList;
    }

    /** Setter */
    public void setEmail(String email) {
        this.email = email;
    }

    public void setUsername(String username) {
        this.username = username;
    }


    public void setBio(String bio) {
        this.bio = bio;
    }

    public void setPhoto(String photo) {
        this.photo = photo;
    }

    public void setTag(Tag tag){
        this.tagList.add(tag);
    }
    /**
     * Sostituisce la lista delle competenze dell'utente.
     * @param newList la lista aggiornata
     */
    public void replaceTag(List<Tag> newList){
        this.tagList = new ArrayList<>(newList);
    }

    public void setFirstAccess(Boolean firstAccess){
        this.firstAccess = firstAccess;
    }
}