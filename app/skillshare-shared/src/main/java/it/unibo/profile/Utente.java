package it.unibo.profile;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import it.unibo.skill.Competenza;

public class Utente implements Serializable {

    private String email;
    private String username;
    private String bio;
    private String foto;
    private List<Competenza> competenze = new ArrayList<>();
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

    public List<Competenza> getCompetenze(){
        return competenze;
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

    public void setCompetenza(Competenza oggettoCompetenza){
        this.competenze.add(oggettoCompetenza);
    }
    /**
     * Sostituisce la lista delle competenze dell'utente.
     * @param nuovaLista la lista aggiornata
     */
    public void replaceCompetenze(List<Competenza> nuovaLista){
        this.competenze = new ArrayList<>(nuovaLista);
    }
    
    public void setPrimoAccesso(Boolean primoAccesso){
        this.isPrimoAccesso = primoAccesso;
    }
}