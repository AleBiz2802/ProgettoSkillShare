package it.unibo.review;

import java.io.Serializable;

/** Le statistiche riguarda un annuncio 
 * Conitene il punteggio di averaggio dell'annuncio e i conti delle recensioni negative (0-5) e positive (6-10)
 */
public class ReviewStatistics implements Serializable {

    private double averageRating;
    private int positiveCount;
    private int negativeCount;

    public ReviewStatistics(){}

    public ReviewStatistics(double averageRating, int positiveCount, int negativeCount ) {
        this.averageRating = averageRating;
        this.positiveCount = positiveCount;
        this.negativeCount = negativeCount;

    }

    //GETTER

    public double getAvgRating(){
        return this.averageRating;
    }
    public int getPositiveCount(){
        return this.positiveCount;
    }
    public int getNegativeCount(){
        return this.negativeCount;
    }

    //SETER
    public void setAvgRating (double avgRating){
        this.averageRating = avgRating;
    }
    public void setPositiveCount (int positiveCount){
        this.positiveCount = positiveCount;
    }
    public void getNegativeCount (int negativeCount){
        this.negativeCount = negativeCount;
    }

    public int getTotalCount() {
    return positiveCount + negativeCount;
}
}