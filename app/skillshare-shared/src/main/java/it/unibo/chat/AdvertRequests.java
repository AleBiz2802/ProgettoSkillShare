package it.unibo.chat;

import it.unibo.adv.Advert;
import it.unibo.exchange.ExchangeRequest;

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
}
