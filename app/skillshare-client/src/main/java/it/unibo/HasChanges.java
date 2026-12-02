package it.unibo;

/**
 * Interfaccia per i moduli che possono contenere modifiche non salvate.
 */
public interface HasChanges {

    /**
     * Verifica se sono presenti modifiche non confermate.
     * @return true se ci sono modifiche non salvate, false altrimenti
     */
    boolean hasPendingChanges();

    /**
     * Chiamato quando l'utente abbandona il modulo. I moduli possono usarlo per chiudere finestre o liberare risorse.
     */
    default void onLeave() {
    }

    /**
     * Restituisce il messaggio di conferma dell'abbandono del modulo.
     */
    default String getLeaveMessage() {
        return "Ci sono modifiche non salvate. Vuoi uscire senza salvarle?";
    }
}