package it.unibo.adv;

import java.io.Serializable;

public class Advert implements Serializable {
    String Titolo;
    String Descrizione;
    String DispOraria;
    String nomeCompetenza;
    String mailUtente;
    float CostoPestazione;

    public Advert(){}

    public Advert(String email){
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
    public void setCompetenza(String c){
        this.nomeCompetenza=c;
    }
    public void setCostoPrestazione(float cp){
        this.CostoPestazione=cp;
    }
    public void setMailUtente(String e ){this.mailUtente=e;}
    public String getTitolo(){
        return this.Titolo;
    }
    public String getDescrizione(){
        return this.Descrizione;
    }
    public String getDispOraria(){
        return this.DispOraria;
    }
    public String getCompetenza(){
        return this.nomeCompetenza;
    }
    public String getMailUtente(){
        return this.mailUtente;
    }

}
