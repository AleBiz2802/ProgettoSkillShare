package it.unibo.skill;

import com.google.gwt.user.client.rpc.AsyncCallback;
import java.util.List;

/**
 * Strategia per recuperare i suggerimenti delle competenze.
 */
@FunctionalInterface
public interface TagSuggester {

    /**
     * Cerca i tag corrispondenti al testo inserito,
     * escludendo quelli già selezionati.
     *
     * @param text testo da cercare
     * @param excluded tag già selezionati
     * @param callback callback per restituire i suggerimenti
     */
    void suggest(String text, List<Tag> excluded,
                 AsyncCallback<List<Tag>> callback);
}