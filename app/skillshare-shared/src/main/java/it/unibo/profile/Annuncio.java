package it.unibo.profile;
import it.unibo.skill.Competenza;

import java.io.Serializable;

public class Annuncio implements Serializable {
    String Titolo;
    String Descrizione;
    String DispOraria;
    Competenza competenza;
    String mailUtente;
    float CostoPestazione;

    public Annuncio(){}

    public Annuncio(String email){
        this.mailUtente=email;
    }

    public void setTitolo(String t){
        this.Titolo = t;
    }
    public void setDescrizione(String d){
        this.Descrizione = d;
    }
    public void setDispOraria(String dO){
        this.DispOraria=dO;
    }
    public void setCompetenza(Competenza c){
        this.competenza=c;
    }
    public void setCostoPestazione(float cp){
        this.CostoPestazione=cp;
    }
    public String getTitolo(){
        return this.Titolo;
    }
    public String getDescrizione(){
        return this.Descrizione;
    }
    public String getDispOraria(){
        return this.DispOraria;
    }
    public Competenza getCompetenza(){
        return this.competenza;
    }
    public String getMailUtente(){
        return this.mailUtente;
    }

}
