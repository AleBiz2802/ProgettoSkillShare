package it.unibo.profile;

import it.unibo.DatabaseCore;
import org.mapdb.Serializer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentMap;

public class advAdderExecutor extends advRepository {
    /**
     * Salva un nuovo annuncio.
     * Se mail e titolo non sono presenti ritorna falso
     * Se la mail non è presente come chiave sul db, allora viene inserita con la sua lista di annunci
     * Se l'aggiunta dell'annuncio va a buon fine, ritorna true.
     *
     * @param annuncio annuncio da salvare
     * @return <b>true</b> se l'annuncio è stato salvato, <br> <b>false</b> se i dati sono {@code null} o esiste sul db
     *
     */
    public boolean saveOnDb(Annuncio annuncio){
        if (annuncio == null || annuncio.getTitolo() == null || annuncio.getMailUtente() == null)
            return false;

        ConcurrentMap<String, List<Annuncio>> advs = advs();
        String mail = annuncio.getMailUtente();

        List<Annuncio> advsUser = advs.get(mail);
        if (advsUser == null) {
            advsUser = new ArrayList<>();
        }

        for (Annuncio a : advsUser) {
            if (annuncio.getTitolo().equals(a.getTitolo()))
                return false;
        }

        advsUser.add(annuncio);
        advs.put(mail, advsUser);
        DatabaseCore.commit();
        return true;
    }
}
