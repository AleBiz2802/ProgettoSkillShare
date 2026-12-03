package it.unibo.exchange;

import java.io.Serializable;
import java.util.List;

import it.unibo.skill.Tag;

public class ExchangeHistoryEvent implements Serializable{
    private String advTitle;
    private List<Tag> skills;

    public ExchangeHistoryEvent(){}

     public ExchangeHistoryEvent(String advTitle,List<Tag> skills){
        this.advTitle = advTitle;
        this.skills = skills;
     }

     /** Getter */

     public String getAdvTitle(){
        return advTitle;
     }

     public List<Tag> getSkills(){
        return skills;
     }

    
}
