package it.unibo.profile;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import it.unibo.skill.Tag;

public class Utente implements Serializable {
    private static final long serialVersionUID = 6529685098267757690L;
    private String email;
    private String username;
    private String bio;
    private String foto;
    private List<Tag> tagList = new ArrayList<>();
    private Boolean isPrimoAccesso = true;

    @SuppressWarnings("unused")
    public Utente() {
    }

    public Utente(String email) {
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

    public String getFoto() {
        return foto;
    }
    
    public Boolean getPrimoAccesso(){
        return isPrimoAccesso;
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

    public void setFoto(String foto) {
        this.foto = foto;
    }

    public void setTag(Tag oggettoTag){
        this.tagList.add(oggettoTag);
    }
    /**
     * Sostituisce la lista delle competenze dell'utente.
     * @param nuovaLista la lista aggiornata
     */
    public void replaceTag(List<Tag> nuovaLista){
        this.tagList = new ArrayList<>(nuovaLista);
    }
    
    public void setPrimoAccesso(Boolean primoAccesso){
        this.isPrimoAccesso = primoAccesso;
    }


}