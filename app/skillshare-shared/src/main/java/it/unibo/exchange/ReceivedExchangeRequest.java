package it.unibo.exchange;

import java.io.Serializable;

/**
 * Richiesta di scambio ricevuta con il titolo dell'annuncio associato.
 */
public final class ReceivedExchangeRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private ExchangeRequest request;
    private String advertTitle;

    private ReceivedExchangeRequest() {
    }

    public ReceivedExchangeRequest(ExchangeRequest request, String advertTitle) {
        this.request = request;
        this.advertTitle = advertTitle;
    }

    public ExchangeRequest getRequest() {
        return request;
    }

    /**
     * @return il titolo dell'annuncio, oppure null se non disponibile
     */
    public String getAdvertTitle() {
        return advertTitle;
    }
}