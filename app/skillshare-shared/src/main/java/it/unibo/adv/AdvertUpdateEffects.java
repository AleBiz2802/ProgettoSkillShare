package it.unibo.adv;

import java.io.Serializable;

/**
 * Effetti della modifica di un annuncio sulle sue richieste di scambio.
 * <p>
 * Conta le richieste che verrebbero invalidate o annullate e gli scambi accettati e non conclusi che perderebbero la
 * fascia oraria o una Competenza di interesse.
 * </p>
 */
public class AdvertUpdateEffects implements Serializable {
    private static final long serialVersionUID = 1234567890L;

    private int invalidated;
    private int cancelled;
    private int accepted;

    public AdvertUpdateEffects() {}

    /**
     * @param invalidated le richieste che verrebbero invalidate
     * @param cancelled   le richieste che verrebbero annullate
     * @param accepted    gli scambi accettati e non conclusi che perderebbero la fascia oraria o una Competenza di
     *                    interesse
     */
    public AdvertUpdateEffects(int invalidated, int cancelled, int accepted) {
        this.invalidated = invalidated;
        this.cancelled = cancelled;
        this.accepted = accepted;
    }

    /** @return il numero di richieste che verrebbero invalidate */
    public int getInvalidated() {
        return invalidated;
    }

    /** @return il numero di richieste che verrebbero annullate */
    public int getCancelled() {
        return cancelled;
    }

    /** @return il numero di scambi accettati e non conclusi che perderebbero la fascia oraria o una Competenza di interesse */
    public int getAccepted() {
        return accepted;
    }

    /** @return {@code true} se la modifica non tocca alcuna richiesta */
    public boolean isEmpty() {
        return invalidated == 0 && cancelled == 0 && accepted == 0;
    }
}
