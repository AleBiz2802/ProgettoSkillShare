package it.unibo.review;

import java.io.Serializable;
import java.util.Date;

/**
 * Rappresenta una recensione anonima associata a un annuncio.
 * Contiene una valutazione numerica, un commento testuale
 * e la data di creazione.
 */
public class Review implements Serializable {
    private Long id;
    private Long advertId;
    private Integer rating;
    private String comment;
    private Date creationDate;

    public Review(){}

    public Review(Long advertId, Integer rating, String comment,Date creationDate) {
        this.advertId = advertId;
        this.rating = rating;
        this.comment = comment;
        this.creationDate = creationDate;
    }

    //GETTER
    public Long getId(){
        return this.id;
    }
    public Long getAdvertId(){
        return this.advertId;
    }
    public Integer getRating(){
        return this.rating;
    }
    public String getComment(){
        return this.comment;
    }
    public Date getCreationDate(){
        return this.creationDate;
    }
        
    //SETTER
    public void setId(Long id){
        this.id = id;
    }
    public void setAdvertId(Long advertId){
        this.advertId = advertId;
    }
    public void setRating(Integer rating){
        this.rating = rating;
    }
    
    public void setComment(String comment){
        this.comment = comment;
    }
    public void setCreationDate(Date creationDate){
        this.creationDate = creationDate;
    }


    
}
