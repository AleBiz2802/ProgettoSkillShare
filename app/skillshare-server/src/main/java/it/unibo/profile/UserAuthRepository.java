package it.unibo.profile;

import it.unibo.DatabaseCore;
import org.mapdb.DB;
import org.mapdb.Serializer;

import java.util.Locale;
import java.util.concurrent.ConcurrentMap;

/**
 * Implementazione di {@link AuthenticationInterface} basata su MapDB.
 * <p>
 * Estende {@link RegistrationExecutor}, da cui eredita l'accesso alla mappa
 * persistente degli utenti e i metodi di normalizzazione dell'email, e aggiunge
 * la verifica dell'esistenza di un utente tramite la sua email.
 * </p>
 *
 * @see AuthenticationInterface
 * @see RegistrationExecutor
 */
public class UserAuthRepository implements AuthenticationInterface {
    /**
     * Normalizza l'email rimuovendo gli spazi iniziali e finali
     * e convertendola in minuscolo.
     */
    protected ConcurrentMap<String, StoredUser> getDb() {
        DB db = DatabaseCore.getDB();

        return db.hashMap("utenti", Serializer.STRING,Serializer.JAVA).createOrOpen();
    }
    /**
     * Normalizza l'email rimuovendo gli spazi iniziali e finali
     * e convertendola in minuscolo.
     */
    public String normalizzaEmail(String email) {
        if (email == null) return null;
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public StoredUser trovaPerEmail(String email) {
        String emailNormalizzata =
                normalizzaEmail(email);

        if (emailNormalizzata == null ||
                emailNormalizzata.isEmpty()) {
            return null;
        }

        return getDb().get(emailNormalizzata);
    }
}