package it.unibo;

import java.io.Serializable;

public class Utente implements Serializable {

    private String email;
    private String bio;
    private String foto;

    public Utente() {
    }

    public Utente(String email) {
        this.email = email;
    }

    /** Getter */
    public String getEmail() {
        return email;
    }

    public String getBio() {
        return bio;
    }

    public String getFoto() {
        return foto;
    }

    /** Setter */
    public void setEmail(String email) {

        this.email = email;
    }

    public void setBio(String bio) {

        this.bio = bio;
    }

    public void setFoto(String foto) {
        this.foto = foto;
    }
}