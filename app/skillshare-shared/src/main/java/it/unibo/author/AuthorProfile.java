package it.unibo.author;

import java.io.Serializable;
import java.util.List;

import it.unibo.skill.Tag;

public class AuthorProfile implements Serializable {
    private String username;
    private String biography;
    private Boolean hasPhoto;
    private List<Tag> tags;

    public AuthorProfile(){}

    public AuthorProfile(String username,String biography,boolean hasPhoto,List<Tag> tags){
        this.username = username;
        this.biography = biography;
        this.hasPhoto = hasPhoto;
        this.tags = tags;

        
    }
    /** Getter */
   
     public String getUsername() {
        return username;
    }

    public String getBio() {
        return biography;
    }

    public Boolean getHasPhoto() {
        return hasPhoto;
    }

    public List<Tag> getTag(){
        return tags;
    }

    /** Setter */
    public void setHasPhoto(Boolean hasPhoto){
        this.hasPhoto = hasPhoto;
    }
    
}
