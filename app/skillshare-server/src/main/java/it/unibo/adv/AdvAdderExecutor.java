package it.unibo.adv;

import it.unibo.DatabaseCore;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentMap;

public class AdvAdderExecutor extends AdvRepository {
    /**
     * Salva un nuovo annuncio.
     * Se mail e titolo non sono presenti ritorna falso
     * Se la mail non è presente come chiave sul db, allora viene inserita con la sua lista di annunci
     * Se l'aggiunta dell'annuncio va a buon fine, ritorna true.
     *
     * @param advert annuncio da salvare
     * @return <b>true</b> se l'annuncio è stato salvato, <br> <b>false</b> se i dati sono {@code null} o esiste sul db
     *
     */
    public boolean saveOnDb(Advert advert){
        if (advert == null || advert.getTitolo() == null || advert.getMailUtente() == null)
            return false;

        ConcurrentMap<String, List<Advert>> advs = advs();
        String mail = advert.getMailUtente();

        List<Advert> advsUser = advs.get(mail);
        if (advsUser == null) {
            advsUser = new ArrayList<>();
        }

        for (Advert a : advsUser) {
            if (advert.getTitolo().equals(a.getTitolo()))
                return false;
        }

        advsUser.add(advert);
        advs.put(mail, advsUser);
        DatabaseCore.commit();
        return true;
    }
}
