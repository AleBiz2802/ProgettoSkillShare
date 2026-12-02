package it.unibo.adv;

/**
 * Accesso all'archivio completo degli annunci, compresi quelli rimossi.
 * <p>Usato da chi deve mostrare anche gli annunci {@link AdvertStatus#REMOVED}, che {@link AdvInterface} non
 * restituisce.</p>
 */
public interface AdvArchiveInterface {

    /**
     * Cerca un annuncio tramite il suo identificativo, in qualunque stato.
     * @param id identificativo dell'annuncio
     * @return l'annuncio trovato; {@code null} se non esiste o l'identificativo è {@code null}
     */
    Advert searchAnyAdvertById(String id);
}
