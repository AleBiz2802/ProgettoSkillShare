package it.unibo.skill;

import it.unibo.DatabaseCore;
import org.mapdb.Serializer;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentMap;

import static it.unibo.skill.TagValidator.key;

/**
 * Repository dei tag su MapDB.
 * Gestisce un catalogo persistente di tag, indicizzati per nome normalizzato.
 * Permette di creare nuovi tag e ottenere suggerimenti senza duplicati.
 */
public class TagRepository{
    private static final int TAG_LIST_SIZE = 9;
    /**
     * Restituisce la collezione dei tag,
     * indicizzata per chiave normalizzata.
     *
     * @return la collezione dei tag
     */
    protected ConcurrentMap<String, Tag> tags() {
        return DatabaseCore.getDB()
                .hashMap("tags", Serializer.STRING, Serializer.JAVA)
                .createOrOpen();
    }
    /**
     * Normalizza il nome del tag e verifica se esiste già nel database.
     * Se il tag esiste, restituisce quello presente; altrimenti ne crea uno nuovo.
     *
     * @param name il nome del tag
     * @return il tag esistente, se presente, oppure il nuovo tag creato
     * @throws IllegalArgumentException se il nome è null o non supera la validazione
     */
    public Tag findOrCreate(String name) {
        if (name == null) {
            throw new IllegalArgumentException(TagError.TOO_SHORT.getMessage());
        }

        String nomeNormalizzato = TagValidator.normalize(name);
        TagError errore = TagValidator.validate(nomeNormalizzato);

        if (errore != null) {
            throw new IllegalArgumentException(errore.getMessage());
        }

        String key = key(nomeNormalizzato);

        Tag nuovoTag = new Tag(nomeNormalizzato);
        Tag tagEsistente = tags().putIfAbsent(key, nuovoTag);

        if (tagEsistente != null) {
            return tagEsistente;
        }

        DatabaseCore.getDB().commit();
        return nuovoTag;
    }

    /** Restituisce una lista di {@value #TAG_LIST_SIZE} tag che iniziano con il prefisso specificato,
     * escludendo quelli presenti nella lista di tag esclusi.
     * @param prefix il prefisso da cercare
     * @param excludedTags la lista di tag da escludere dai risultati
     * @return la lista dei tag suggeriti
     */
    public List<Tag> suggest(String prefix, List<Tag> excludedTags){

        if (prefix == null || prefix.trim().isEmpty()) {
            return List.of();
        }
        String prefixKey = key(prefix);
        List<Tag> esclusi = excludedTags == null? List.of(): excludedTags;

        return tags().entrySet().stream()
            .filter(entry -> entry.getKey().startsWith(prefixKey))
            .filter(entry -> esclusi.stream().noneMatch(tag ->
                key(tag.getName()) .equals(entry.getKey())))
                .sorted(Map.Entry.comparingByKey()).limit(TAG_LIST_SIZE).map(Map.Entry::getValue).toList();
    }
}