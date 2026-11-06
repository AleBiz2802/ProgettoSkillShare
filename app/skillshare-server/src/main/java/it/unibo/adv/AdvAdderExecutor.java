package it.unibo.adv;

import it.unibo.DatabaseCore;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentMap;

public class AdvAdderExecutor extends AdvRepository {
    /**
     * Salva un nuovo annuncio nella lista degli annunci dell'utente.
     * Se l'email non è presente come chiave sul db, viene inserita con la sua lista di annunci.
     * Più annunci dello stesso utente possono avere lo stesso titolo.
     *
     * @param email email dell'utente autore, usata come chiave
     * @param advert annuncio da salvare
     * @return <b>true</b> se l'annuncio è stato salvato, <br> <b>false</b> se i dati sono {@code null}
     *
     */
    public boolean saveOnDb(String email, Advert advert){
        if (advert == null || email == null)
            return false;

        ConcurrentMap<String, List<Advert>> advs = advs();

        List<Advert> advsUser = advs.get(email);
        if (advsUser == null) {
            advsUser = new ArrayList<>();
        }

        advsUser.add(advert);
        advs.put(email, advsUser);
        DatabaseCore.commit();
        return true;
    }
}
