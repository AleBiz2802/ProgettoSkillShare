package it.unibo.skill;

import java.text.Normalizer;
import java.util.Collection;
import java.util.Locale;

/** Classe utilizzata per fare varie verifiche sui tag inseriti. */
public class TagValidator {

    /** Numero minimo di lettere che un tag deve contenere. */
    public static final int MIN_LETTERS = 3;

    /** Numero massimo di suggerimenti restituiti. */
    public static final int TAG_LIST_SIZE = 9;

    /** Caratteri ammessi nei tag: lettere (anche accentate) e spazi. */
    public static final String ALLOWED_CHARACTERS_REGEX = "[A-Za-zÀ-ÅÇ-ÖØ-åç-öø-ÿŸ ]*";

    /**
     * Normalizza il nome del tag eliminando gli spazi laterali e sostituendo le sequenze di spazi con uno spazio
     * singolo.
     * @param name nome da normalizzare
     * @return nome normalizzato
     */
    public static String normalize(String name) {
        return name.trim().replaceAll("\\s+", " ");
    }

    /**
     * Verifica se due nomi di tag hanno la stessa chiave normalizzata.
     */
    public static boolean areEquivalent(String tagA, String tagB) {
        return key(tagA).equals(key(tagB));
    }

    /**
     * Cerca il primo tag equivalente al nome indicato.
     * @param candidates tag tra cui cercare
     * @param name       nome del tag da cercare
     * @return tag equivalente, oppure null se assente
     */
    public static Tag findEquivalent(Collection<Tag> candidates, String name) {
        for (Tag candidate : candidates) {
            if (candidate != null && candidate.getName() != null && areEquivalent(candidate.getName(), name)) {
                return candidate;
            }
        }
        return null;
    }

    /**
     * Verifica che il nome contenga almeno tre lettere e soltanto caratteri ammessi.
     * @param name nome da verificare
     * @return null se valido, altrimenti l'errore riscontrato
     */
    public static TagError validate(String name) {
        if (name == null) {
            return TagError.TOO_SHORT;
        }

        String nameToCheck = normalize(name);

        if (!nameToCheck.matches(ALLOWED_CHARACTERS_REGEX)) {
            return TagError.INVALID_CHARACTERS;
        }

        if (nameToCheck.replace(" ", "").length() < MIN_LETTERS) {
            return TagError.TOO_SHORT;
        }

        return null;
    }

    /**
     * Costruisce la chiave normalizzata del tag: minuscola, senza accenti e senza spazi superflui.
     * @param name nome del tag
     * @return chiave normalizzata
     */
    public static String key(String name) {
        return Normalizer.normalize(normalize(name).toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("[\\u0300-\\u036f]", "");
    }

    /**
     * Verifica se un tag inizia con il prefisso cercato. Il confronto ignora maiuscole, accenti e spazi superflui.
     * @param tagName nome del tag
     * @param prefix  testo inserito dall'utente
     * @return true se il tag corrisponde al prefisso
     */
    public static boolean matchesSuggestion(String tagName, String prefix) {
        if (tagName == null || prefix == null || prefix.trim().isEmpty()) {
            return false;
        }

        return key(tagName).startsWith(key(prefix));
    }
}
