package it.unibo.skill;

import java.io.Serializable;

public class Competenza implements Serializable{

    private String nome;
    private String descrizione;

    @SuppressWarnings("unused")
    public Competenza() {
    }

    public Competenza(String nome, String descrizione){
        this.nome = nome;
        this.descrizione = descrizione;
    }
    
     /** Getter */
    public String getNome() {
        return nome;
    }

    public String getDescrizione() {
        return descrizione;
    }


    /** Setter */
    public void setNome(String nome) {
        this.nome = nome;
    }
    public void setDescrizione(String descrizione){
        this.descrizione = descrizione;
    }
}