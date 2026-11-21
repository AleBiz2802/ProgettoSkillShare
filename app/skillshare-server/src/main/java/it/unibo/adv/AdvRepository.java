package it.unibo.adv;

import it.unibo.DatabaseCore;
import org.mapdb.Serializer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

/**Repository degli annunci su MapDB.
 * @see AdvInterface
 */
public class AdvRepository implements AdvInterface {

    /**Restituisce la collezione degli annunci, indicizzata per identificativo.
     * @return la collezione degli annunci
     * @implNote L'accesso diretto alla collezione non è consentito fuori dal package. Vi si accede con i metodi pubblici
     */
    protected ConcurrentMap<String, Advert> advs() {
        return DatabaseCore.getDB()
                .hashMap("adverts", Serializer.STRING, Serializer.JAVA)
                .createOrOpen();
    }

    /** {@inheritDoc} */
    @Override
    public void saveAdvert(Advert adv) {
        saveAdvertWithoutCommit(adv);
        DatabaseCore.commit();
    }

    public void saveAdvertWithoutCommit(Advert adv) {
        if (adv == null || adv.getId() == null || adv.getId().isBlank()) {
            throw new IllegalArgumentException("L'annuncio e il suo identificativo sono obbligatori");
        }

        advs().put(adv.getId(), adv);
    }

    /**{@inheritDoc}*/
    @Override
    public Advert searchAdvertById(String id) {
        if (id == null) return null;
        return advs().get(id);
    }

    /** {@inheritDoc} */
    @Override
    public List<Advert> getAdvertsByAuthor(String username) {
        if (username == null) return new ArrayList<>();

        return advs().values().stream()
                .filter(adv -> username.equals(adv.getAuthor()))
                .sorted(Comparator.comparing(Advert::getPublicationDate, Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toCollection(ArrayList::new)); // .toCollection(() -> new ArrayList<>())
    }
    public void removeAdvert(Advert adv){
        if (adv == null || adv.getId() == null || adv.getId().isBlank())
            throw new IllegalArgumentException("Non è possibile eliminare l'annuncio");

        if(advs().containsKey(adv.getId())){
            advs().remove(adv.getId());
            DatabaseCore.commit();
        }else{
            throw new IllegalArgumentException("L'annuncio non esiste");
        }
    }
}
