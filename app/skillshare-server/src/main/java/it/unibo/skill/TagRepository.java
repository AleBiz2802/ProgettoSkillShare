package it.unibo.skill;

import it.unibo.database.CollectionName;
import it.unibo.database.DatabaseCore;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentMap;

import static it.unibo.skill.TagValidator.key;

/**
 * Repository dei tag su MapDB.
 * <p> I tag sono indicizzati per nome normalizzato. </p>
 * @implNote Le scritture non aprono transazioni né fanno commit: se ne occupa il manager con {@link it.unibo.database.TransactionRunner}.
 */
public class TagRepository {
    private static final int TAG_LIST_SIZE = 9;

    /**
     * Recupera la collezione dei tag, indicizzata per chiave normalizzata.
     *
     * @return collezione dei tag
     */
    protected ConcurrentMap<String, Tag> tags() {
        return DatabaseCore.collection(CollectionName.TAGS);
    }

    /**
     * Normalizza il nome del tag e verifica se esiste già nel database.
     * Se il tag esiste, restituisce quello presente; altrimenti ne crea uno nuovo.
     * @param name il nome del tag
     * @return il tag esistente, se presente, oppure il nuovo tag creato
     * @throws TagException se il nome del tag non rispetta i requisiti di formato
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
     * Restituisce una lista di {@value #TAG_LIST_SIZE} tag che iniziano con il prefisso specificato,
     * escludendo quelli presenti nella lista di tag esclusi.
     * @param prefix       il prefisso da cercare
     * @param excludedTags la lista di tag da escludere dai risultati
     * @return la lista dei tag suggeriti
     */
    public List<Tag> suggest(String prefix, List<Tag> excludedTags) {
        if (prefix == null || prefix.trim().isEmpty()) return List.of();

        String prefixKey = key(prefix);
        List<Tag> esclusi = excludedTags == null ? List.of() : excludedTags;
        return tags().entrySet().stream()
				.filter(entry -> entry.getKey().startsWith(prefixKey))
				.filter(entry -> esclusi.stream().noneMatch(tag -> key(tag.getName()).equals(entry.getKey())))
				.sorted(Map.Entry.comparingByKey()).limit(TAG_LIST_SIZE).map(Map.Entry::getValue).toList();
    }

    /**
     * Restituisce tutti i tag presenti nel catalogo, ordinati per chiave normalizzata.
     * @return lista completa dei tag
     */
    public List<Tag> listTags() {
        return tags().entrySet().stream().sorted(Map.Entry.comparingByKey()).map(Map.Entry::getValue).toList();
    }
}