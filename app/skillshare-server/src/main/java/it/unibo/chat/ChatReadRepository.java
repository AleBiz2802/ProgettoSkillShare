package it.unibo.chat;

import it.unibo.database.CollectionName;
import it.unibo.database.DatabaseCore;

import java.util.Date;
import java.util.concurrent.ConcurrentMap;

/** Repository delle letture delle chat su MapDB */
public class ChatReadRepository {
    /** Separa lettore e altro utente nella chiave: non può comparire in uno username. */
    private static final String KEY_SEPARATOR = "|";

    /** La chiave è del tipo {@code lettore} {@link KEY_SEPARATOR} {@code altroUtente}.
     * @return la chiave della lettura della chat tra due utenti. */
    private static String key(String reader, String other) {
        return reader + KEY_SEPARATOR + other; // userA|userB
    }

    /** @return la collezione delle letture, indicizzata per lettore e altro utente. */
    private ConcurrentMap<String,Date> reads() {
        return DatabaseCore.collection(CollectionName.CHAT_READS);
    }

    /**
     * Salva l'istante dell'ultima lettura della chat, sostituendo quello precedente.
     * @param reader username del lettore
     * @param other  username dell'altro utente della chat
     * @param readAt istante della lettura
     * @throws IllegalArgumentException se uno dei tre argomenti è {@code null}
     */
    public void saveLastRead(String reader, String other, Date readAt) {
        if (reader == null || other == null || readAt == null) {
            throw new IllegalArgumentException("Lettore, altro utente e istante della lettura sono obbligatori");
        }
        reads().put(key(reader, other), readAt);
    }

    /**
     * @return l'istante dell'ultima lettura della chat con {@code other} da parte di {@code reader}; {@code null} se
     * non l'ha mai letta o se uno dei due username è {@code null}
     */
    public Date findLastRead(String reader, String other) {
        if (reader == null || other == null) {
            return null;
        }
        return reads().get(key(reader, other));
    }
}
