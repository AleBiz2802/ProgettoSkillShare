package it.unibo.database;

import org.mapdb.Serializer;
import org.mapdb.serializer.GroupSerializer;
import org.mapdb.serializer.SerializerArrayTuple;

/**
 * Collezioni ordinate del database: mappe ordinate per una chiave composta.
 * @implNote Il nome è quello salvato su disco
 */
public enum SortedCollectionName {
    /**
     * I messaggi delle chat, con chiave la tupla {@code (utenteA, utenteB, istante, id)} e i due utenti in ordine
     * alfabetico
     */
    CHAT_MESSAGES("chatMessages", new SerializerArrayTuple(Serializer.STRING, Serializer.STRING, Serializer.LONG, Serializer.STRING));

    private final String name;
    private final GroupSerializer<?> keySerializer;

    SortedCollectionName(String name, GroupSerializer<?> keySerializer) {
        this.name = name;
        this.keySerializer = keySerializer;
    }

    /**
     * Restituisce il nome della collezione nel database.
     * @return il nome salvato su disco
     */
    public String getName() {
        return name;
    }

    /**
     * Restituisce il serializzatore delle chiavi della collezione, che ne stabilisce anche l'ordine.
     * @return il serializzatore delle chiavi
     */
    public GroupSerializer<?> getKeySerializer() {
        return keySerializer;
    }
}
