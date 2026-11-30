package it.unibo.skill;

import com.google.gwt.user.client.rpc.AsyncCallback;

import java.util.ArrayList;
import java.util.List;

/**
 * Strategia che recupera i suggerimenti da un catalogo locale.
 */
public class TagCatalog implements TagSuggester {


    private final List<Tag> tags = new ArrayList<>();

    /**
     * Aggiorna il catalogo delle competenze disponibili.
     * @param catalog nuovo catalogo, oppure null per svuotarlo
     */
    public void setCatalog(List<Tag> catalog) {
        tags.clear();

        if (catalog != null) {
            for (Tag tag : catalog) {
                if (tag != null && tag.getName() != null && TagValidator.key(tag.getName()) != null && TagValidator.findEquivalent(tags, tag.getName()) == null) {
                    tags.add(tag);
                }
            }
        }
    }

    /**
     * Cerca nel catalogo i tag che iniziano con il testo inserito, escludendo quelli già selezionati.
     */
    @Override
    public void suggest(String text, List<Tag> excluded, AsyncCallback<List<Tag>> callback) {

        List<Tag> suggestions = new ArrayList<>();
        String query = TagValidator.key(text);

        if (query == null || query.isEmpty()) {
            callback.onSuccess(suggestions);
            return;
        }

        Tag exact = TagValidator.findEquivalent(tags, text);

        if (exact != null && !isExcluded(exact, excluded)) {
            suggestions.add(exact);
        }

        for (Tag tag : tags) {
            String tagKey = TagValidator.key(tag.getName());

            if (tagKey != null && TagValidator.matchesSuggestion(tag.getName(), text) && !isExcluded(tag, excluded) && TagValidator.findEquivalent(suggestions, tag.getName()) == null) {

                suggestions.add(tag);
            }

            if (suggestions.size() >= TagValidator.TAG_LIST_SIZE) {
                break;
            }
        }

        callback.onSuccess(suggestions);
    }

    private boolean isExcluded(Tag tag, List<Tag> excluded) {
        return excluded != null && TagValidator.findEquivalent(excluded, tag.getName()) != null;
    }
}