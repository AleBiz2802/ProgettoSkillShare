package it.unibo.skill;

import it.unibo.DatabaseCore;
import org.mapdb.Serializer;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentMap;

/**
 * Repository dei tag su MapDB.
 * Gestisce un catalogo persistente di tag, indicizzati per nome normalizzato.
 * Permette di creare nuovi tag e ottenere suggerimenti senza duplicati.
 */
public class TagRepository{
    private TagValidator validator = new TagValidator();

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

        String nomeNormalizzato = validator.normalize(name);

        TagError errore = validator.validateTag(nomeNormalizzato);

        if (errore != null) {
            throw new IllegalArgumentException(errore.getMessage());
        }

        String key = validator.key(nomeNormalizzato);

        Tag nuovoTag = new Tag(nomeNormalizzato);
        Tag tagEsistente = tags().putIfAbsent(key, nuovoTag);

        if (tagEsistente != null) {
            return tagEsistente;
        }

        DatabaseCore.getDB().commit();
        return nuovoTag;
    }

    /**
     * Normalizza il nome del tag e verifica se esiste già nel database.
     * Se il tag esiste, restituisce quello presente; altrimenti ne crea uno nuovo.
     *
     * @param name il nome del tag
     * @return il tag esistente, se presente, oppure il nuovo tag creato
     * @throws IllegalArgumentException se il nome è null o non supera la validazione
     */
    public List<Tag> suggest(String prefix, List<Tag> excludedTags){

        if (prefix == null || prefix.trim().isEmpty()) {
            return List.of();
        }
        String prefixKey = validator.key(prefix);
        List<Tag> esclusi = excludedTags == null? List.of(): excludedTags;

        return tags().entrySet().stream()
            .filter(entry -> entry.getKey().startsWith(prefixKey))
            .filter(entry -> esclusi.stream().noneMatch(tag ->
                validator.key(tag.getNome()) .equals(entry.getKey())))
                .sorted(Map.Entry.comparingByKey()).limit(9).map(Map.Entry::getValue).toList();
    }

}