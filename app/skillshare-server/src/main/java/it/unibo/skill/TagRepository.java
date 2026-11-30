package it.unibo.skill;

import it.unibo.database.CollectionName;
import it.unibo.database.DatabaseCore;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentMap;

import static it.unibo.skill.TagValidator.key;

/**
 * Repository dei tag su MapDB.
 * <p>I tag sono indicizzati per nome normalizzato.</p>
 * @implNote Le scritture non aprono transazioni né fanno commit: se ne occupa il manager con
 * {@link it.unibo.database.TransactionRunner}.
 */
public class TagRepository {

    /**
     * Recupera la collezione dei tag, indicizzata per chiave normalizzata.
     * @return collezione dei tag
     */
    protected ConcurrentMap<String,Tag> tags() {
        return DatabaseCore.collection(CollectionName.TAGS);
    }

    /**
     * Normalizza il nome del tag e verifica se esiste già nel database. Se esiste, restituisce quello presente;
     * altrimenti ne crea uno nuovo.
     * @param name nome del tag
     * @return tag esistente oppure nuovo tag
     * @throws TagException se il nome non rispetta i requisiti
     */
    public Tag findOrCreate(String name) throws TagException {
        TagError error = TagValidator.validate(name);

        if (error != null) {
            throw new TagException(error);
        }

        String normalizedTag = TagValidator.normalize(name);
        String tagKey = key(normalizedTag);

        Tag newTag = new Tag(normalizedTag);
        Tag existingTag = tags().putIfAbsent(tagKey, newTag);

        return existingTag != null ? existingTag : newTag;
    }

    /**
     * Restituisce fino a {@value TagValidator#TAG_LIST_SIZE} tag che iniziano con il prefisso indicato, escludendo
     * quelli già scelti.
     * @param prefix       prefisso da cercare
     * @param excludedTags tag da escludere
     * @return lista dei suggerimenti ordinata per chiave
     */
    public List<Tag> suggest(String prefix, List<Tag> excludedTags) {
        if (prefix == null || prefix.trim().isEmpty()) {
            return List.of();
        }

        List<Tag> excluded = excludedTags == null ? List.of() : excludedTags;

        return tags().entrySet()
                .stream()
                .filter(entry -> TagValidator.matchesSuggestion(entry.getValue().getName(), prefix))
                .filter(entry -> excluded.stream()
                        .noneMatch(tag -> tag != null && tag.getName() != null && key(tag.getName()).equals(entry.getKey())))
                .sorted(Map.Entry.comparingByKey())
                .limit(TagValidator.TAG_LIST_SIZE)
                .map(Map.Entry::getValue)
                .toList();
    }

    /**
     * Restituisce tutti i tag del catalogo, ordinati per chiave normalizzata.
     * @return lista completa dei tag
     */
    public List<Tag> listTags() {
        return tags().entrySet().stream().sorted(Map.Entry.comparingByKey()).map(Map.Entry::getValue).toList();
    }
}
