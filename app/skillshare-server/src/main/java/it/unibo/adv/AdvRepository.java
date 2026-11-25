package it.unibo.adv;

import it.unibo.database.CollectionName;
import it.unibo.database.DatabaseCore;
import it.unibo.skill.Tag;
import it.unibo.skill.TagValidator;

import java.util.*;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

/**
 * Repository degli annunci su MapDB.
 * @implNote Le scritture non aprono transazioni né fanno commit: se ne occupa il manager con
 * {@link it.unibo.database.TransactionRunner}.
 * @see AdvInterface
 */
public class AdvRepository implements AdvInterface {
    /**
     * Restituisce la collezione degli annunci, indicizzata per identificativo.
     * @return la collezione degli annunci
     * @implNote L'accesso diretto alla collezione non è consentito fuori dal package. Vi si accede con i metodi
     * pubblici
     */
    protected ConcurrentMap<String,Advert> advs() {
        return DatabaseCore.collection(CollectionName.ADVERTS);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void saveAdvert(Advert adv) {
        if (adv == null || adv.getId() == null || adv.getId().isBlank()) {
            throw new IllegalArgumentException("L'annuncio e il suo identificativo sono obbligatori");
        }
        advs().put(adv.getId(), adv);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Advert searchAdvertById(String id) {
        if (id == null) {
            return null;
        }
        return advs().get(id);
    }

    /** {@inheritDoc} */
    @Override
    public List<Advert> getAdvertsByAuthor(String username) {
        if (username == null) {
            return new ArrayList<>();
        }

        return advs().values()
                .stream()
                .filter(adv -> username.equals(adv.getAuthor()))
                .sorted(Comparator.comparing(Advert::getPublicationDate, Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toCollection(ArrayList::new)); // .toCollection(() -> new ArrayList<>())
    }

    /** {@inheritDoc} */
    @Override
    public List<Advert> getAdvertsUsingTag(Tag tag, String username) {
        List<Advert> advertsWithTag = new ArrayList<>();
        if (tag == null || tag.getName() == null) {
            return advertsWithTag;
        }
        List<Advert> usersAdverts = getAdvertsByAuthor(username);
        for (Advert adv : usersAdverts) {
            if (adv.getTaughtSkills() != null && TagValidator.findEquivalent(adv.getTaughtSkills(), tag.getName()) != null) {
                advertsWithTag.add(adv);
            }
        }
        return advertsWithTag;
    }

    public void removeAdvert(Advert adv) {
        if (adv == null || adv.getId() == null || adv.getId().isBlank()) {
            throw new IllegalArgumentException("Non è possibile eliminare l'annuncio");
        }

        if (advs().containsKey(adv.getId())) {
            advs().remove(adv.getId());
        } else {
            throw new IllegalArgumentException("L'annuncio non esiste");
        }
    }

    /** {@inheritDoc} */
    public ArrayList<Advert> retrieveAdverts() {
        Iterator<Map.Entry<String,Advert>> iter = advs().entrySet().iterator();
        ArrayList<Advert> adverts = new ArrayList<>();
        while (iter.hasNext()) {
            Map.Entry<String,Advert> entry = iter.next();
            adverts.add(entry.getValue());
        }
        return adverts;
    }
}