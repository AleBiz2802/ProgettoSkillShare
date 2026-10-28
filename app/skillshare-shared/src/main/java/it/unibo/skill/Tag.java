package it.unibo.skill;

import java.io.Serializable;

public class Tag implements Serializable{

    private String nome;

    @SuppressWarnings("unused")
    public Tag() {
    }

    public Tag(String nome){
        this.nome = nome;
    }
    
     /** Getter */
    public String getNome() {
        return nome;
    }

    /** Setter */
    public void setNome(String nome) {
        this.nome = nome;
    }

}