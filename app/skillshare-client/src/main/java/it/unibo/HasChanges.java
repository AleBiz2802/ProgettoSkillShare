package it.unibo;

/**
 * Interfaccia per i moduli che possono contenere modifiche non salvate.
 */
public interface HasChanges {

    /**
     * Verifica se sono presenti modifiche non confermate.
     *
     * @return true se ci sono modifiche non salvate, false altrimenti
     */
    boolean hasPendingChanges();
}