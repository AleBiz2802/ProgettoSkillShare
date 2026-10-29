package it.unibo.adv;

import it.unibo.DatabaseCore;
import it.unibo.profile.Repository;
import org.mapdb.Serializer;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentMap;

/**
 * Repository per l'accesso agli annunci salvati sul database.
 * <p>
 * Gli annunci sono memorizzati in una mappa persistente (MapDB) che associa
 * a ogni email utente la lista dei suoi annunci. Fornisce le operazioni di
 * lettura e la normalizzazione delle email usate come chiave.
 */
public class AdvRepository extends Repository implements AdvInterface {

    /**
     * Restituisce la mappa persistente degli annunci, creandola se non esiste.
     * <p>
     * La chiave è l'email (normalizzata) dell'utente, il valore è la lista dei
     * suoi annunci. I valori sono serializzati con la serializzazione Java,
     * quindi {@link Advert} deve essere {@code Serializable}, e per
     * modificare una lista già salvata occorre rimetterla nella mappa con
     * {@code put}.
     *
     * @return mappa email utente, lista annunci
     */
    protected ConcurrentMap<String, List<Advert>> advs() {
        return DatabaseCore.getDB()
                .hashMap("Annunci", Serializer.STRING, Serializer.JAVA)
                .createOrOpen();
    }

    /**
     * Normalizza un'email rimuovendo spazi e convertendo in minuscolo.
     *
     * @param email email da normalizzare
     * @return <b>email</b> normalizzata oppure <br><b>null</b> se l'input è null
     */
    @Override
    protected String normalizzaEmail(String email) {
        if (email == null) return null;
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Cerca un annuncio di un utente a partire dal titolo.
     * <p>
     * L'email viene normalizzata prima della ricerca. Il confronto del titolo
     * è sensibile alle maiuscole. Gli annunci senza titolo vengono ignorati.
     *
     * @param email  email dell'utente autore dell'annuncio
     * @param titolo titolo dell'annuncio da cercare
     * @return l'annuncio trovato oppure <br><b>null</b> se l'email o il titolo sono nulli
     *         (o l'email è vuota), l'utente non ha annunci o nessun annuncio ha quel titolo
     */
    public Advert findByEmail(String email, String titolo) {
        String emailNormalizzata = normalizzaEmail(email);

        if (emailNormalizzata == null || emailNormalizzata.isEmpty() || titolo == null) {
            return null;
        }

        List<Advert> annunci = advs().get(emailNormalizzata);
        if (annunci == null) {
            return null;
        }
        for (Advert a : annunci) {
            if (titolo.equals(a.getTitolo())) {
                return a;
            }
        }

        return null;
    }
}