package it.unibo;

import org.mapdb.DB;
import org.mapdb.Serializer;

import java.util.Locale;
import java.util.concurrent.ConcurrentMap;

/**
 * Repository degli utenti basato su MapDB.
 */
public class MapDBUserRepository implements UserRepository {

    /**
     * Restituisce la collezione "utenti" dal database attualmente attivo.
     */
    private ConcurrentMap<String, StoredUser> utenti() {
        DB db = DatabaseCore.getDB();

        return db.hashMap("utenti",Serializer.STRING,Serializer.JAVA).createOrOpen();
    }

    /**
     * Normalizza l'email rimuovendo gli spazi iniziali e finali
     * e convertendola in minuscolo.
     */
    private String normalizzaEmail(String email) {
        if (email == null) {
            return null;
        }

        return email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Salva un nuovo utente se l'email non è già presente.
     *
     * @param utente utente da salvare
     * @return true se il salvataggio riesce, false altrimenti
     */
    @Override
    public boolean salva(StoredUser utente) {
        if (utente == null ||
                utente.getProfilo() == null ||
                utente.getProfilo().getEmail() == null) {
            return false;
        }

        String emailNormalizzata =
                normalizzaEmail(utente.getProfilo().getEmail());

        if (emailNormalizzata.isEmpty()) {
            return false;
        }

        ConcurrentMap<String, StoredUser> utenti = utenti();

        // Crea un profilo con email normalizzata
        Utente profiloNormalizzato =
                new Utente(emailNormalizzata);

        profiloNormalizzato.setBio(
                utente.getProfilo().getBio()
        );

        profiloNormalizzato.setFoto(
                utente.getProfilo().getFoto()
        );

        // Mantiene l'hash della password solo lato server
        StoredUser utenteNormalizzato =
                new StoredUser(
                        profiloNormalizzato,
                        utente.getPasswordHash()
                );

        // Inserimento atomico per evitare duplicati
        StoredUser precedente =
                utenti.putIfAbsent(
                        emailNormalizzata,
                        utenteNormalizzato
                );

        if (precedente != null) {
            return false;
        }

        DatabaseCore.commit();
        return true;
    }

    /**
     * Cerca un utente tramite email.
     *
     * @param email email da cercare
     * @return utente trovato oppure null
     */
    @Override
    public StoredUser trovaPerEmail(String email) {
        String emailNormalizzata =
                normalizzaEmail(email);

        if (emailNormalizzata == null ||
                emailNormalizzata.isEmpty()) {
            return null;
        }

        return utenti().get(emailNormalizzata);
    }
}