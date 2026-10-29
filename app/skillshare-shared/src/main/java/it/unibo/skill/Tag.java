package it.unibo.skill;

import java.io.Serializable;

/** Rappresenta un tag di Competenza.
 * <p>
 *     Un tag è caratterizzato da un nome, che deve rispettare i requisiti di formato
 *     definiti in {@link TagValidator}.
 * </p>
 */
public class Tag implements Serializable{

    private String name;

    @SuppressWarnings("unused")
    public Tag() {
    }

    /** Costruisce un nuovo tag con il nome specificato.
     *
     * @param name il nome del tag
     */
    public Tag(String name){
        this.name = name;
    }

     /** Getter */
    public String getName() { return name; }
    /** Setter */
    public void setName(String name) { this.name = name; }

}