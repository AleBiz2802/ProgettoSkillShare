package it.unibo.chat;

import it.unibo.adv.Advert;
import it.unibo.exchange.ExchangeRequest;
import it.unibo.exchange.ExchangeRequestModification;

import java.util.HashMap;
import java.util.Map;
import java.util.Collections;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Voce di una scheda della chat: un annuncio con le richieste della coppia di utenti per quell'annuncio.
 * <p>
 * L'annuncio, anche {@link it.unibo.adv.AdvertStatus#REMOVED}, e le richieste si mostrano nei riquadri
 * <i>Annuncio</i> e <i>Richieste</i>.
 * </p>
 */
public class AdvertRequests implements Serializable {
    private Advert advert;
    /** La <i>Richiesta aperta</i>, {@code null} se assente. */
    private ExchangeRequest openRequest;
    /** Le richieste diverse dalla <i>Richiesta aperta</i>, in ordine di {@link ExchangeRequest#getSentAt()}. */
    private List<ExchangeRequest> otherRequests = new ArrayList<>();
    /** Storico delle modifiche, indicizzato per ID della richiesta. */
    private Map<String,List<ExchangeRequestModification>> modifications = new HashMap<>();

    /** Costruttore necessario per la serializzazione GWT-RPC. */
    public AdvertRequests() {
    }

    /**
     * @param advert        l'annuncio, anche rimosso
     * @param openRequest   la <i>Richiesta aperta</i>, {@code null} se assente
     * @param otherRequests le altre richieste, in ordine di {@code sentAt}
     */
    public AdvertRequests(Advert advert, ExchangeRequest openRequest, List<ExchangeRequest> otherRequests) {
        this.advert = advert;
        this.openRequest = openRequest;
        this.otherRequests = new ArrayList<>(otherRequests);
    }

    public AdvertRequests(Advert advert, ExchangeRequest openRequest, List<ExchangeRequest> otherRequests, Map<String,List<ExchangeRequestModification>> modifications) {

        this(advert, openRequest, otherRequests);

        for (Map.Entry<String,List<ExchangeRequestModification>> entry : modifications.entrySet()) {

            this.modifications.put(entry.getKey(), new ArrayList<>(entry.getValue()));
        }
    }

    public Advert getAdvert() {
        return advert;
    }

    /** @return la <i>Richiesta aperta</i>, {@code null} se assente */
    public ExchangeRequest getOpenRequest() {
        return openRequest;
    }

    /** @return le richieste diverse dalla <i>Richiesta aperta</i>, in ordine di {@code sentAt} */
    public List<ExchangeRequest> getOtherRequests() {
        return otherRequests;
    }

    /**
     * @return tutte le richieste dell'annuncio: la <i>Richiesta aperta</i>, se presente, seguita dalle altre in ordine
     * di {@code sentAt}
     */
    public List<ExchangeRequest> getAllRequests() {
        List<ExchangeRequest> all = new ArrayList<>();
        if (openRequest != null) {
            all.add(openRequest);
        }
        all.addAll(otherRequests);
        return all;
    }

    /** Restituisce lo storico delle modifiche della richiesta indicata. */
    public List<ExchangeRequestModification> getModifications(String requestId) {
        List<ExchangeRequestModification> history = modifications.get(requestId);

        return history == null ? Collections.emptyList() : Collections.unmodifiableList(history);
    }
}
