package it.unibo.skill;

import java.text.Normalizer;
import java.util.Collection;
import java.util.Locale;

/** Classe utilizzata per fare varie verifiche sulle tag inserite */
public class TagValidator {
    /** Numero minimo di lettere che un tag deve contenere */
    public static final int MIN_LETTERS = 3;
    /** Espressione regolare che rappresenta i caratteri ammessi nei tag: lettere (anche accentate) e spazi */
    public static final String ALLOWED_CHARACTERS_REGEX = "[A-Za-zÀ-ÅÇ-ÖØ-åç-öø-ÿŸ ]*";
    /** Normalizza il nome del tag
     * <p>Criteri di normalizzazione:</p>
     * <ul>
     *     <li>Rimozione spazi laterali;</li>
     *     <li>Sostituzione delle sequenze di spazi con spazio singolo;</li>
     * </ul>
     * @param name il nome del tag da normalizzare
     * @return il nome normalizzato
     */
    public static String normalize(String name){
        return name.trim().replaceAll("\\s+", " ");
    }

    /** Verifica se due nomi di tag sono equivalenti
     * <p>Due nomi di tag sono equivalenti se hanno la medesima chiave</p>
     * @param tagA il primo nome di tag
     * @param tagB il secondo nome di tag
     * @return <b>true</b> se i nomi sono equivalenti, <br><b>false</b> altrimenti
     * @see TagValidator#key(String)
     */
    public static boolean areEquivalent(String tagA, String tagB){
        return key(tagA).equals(key(tagB));
    }

    /** Cerca tra i tag indicati quello equivalente al nome dato
     * <p>L'equivalenza è quella di {@link #areEquivalent(String, String)}.</p>
     * @param candidates i tag tra cui cercare; quelli nulli o senza nome vengono ignorati
     * @param name il nome del tag da cercare, non {@code null}
     * @return il primo tag equivalente a {@code name}, <br> {@code null} se non ce ne sono
     */
    public static Tag findEquivalent(Collection<Tag> candidates, String name){
        for (Tag candidate : candidates) {
            if (candidate != null && candidate.getName() != null && areEquivalent(candidate.getName(), name))
                return candidate;
        }
        return null;
    }
    /** Verifica se il nome del tag risponde ai requisiti.
     * <ul>
     *     <li>Il nome deve contenere almeno {@value #MIN_LETTERS} lettere;</li>
     *     <li>Il nome può contenere solo lettere (anche accentate) e spazi.</li>
     * </ul>
     * @param name il nome del tag da verificare
     * @return null se il nome è valido, altrimenti un oggetto {@code TagError} che rappresenta l'errore riscontrato
     */
    public static TagError validate(String name){
        if (name == null) return TagError.TOO_SHORT;

        String nameToCheck = normalize(name);
        if(!nameToCheck.matches(ALLOWED_CHARACTERS_REGEX))
            return TagError.INVALID_CHARACTERS;
        if (nameToCheck.replace(" ", "").length() < MIN_LETTERS)
            return TagError.TOO_SHORT;
        return null;
    }
    /** Costruisce la chiave normalizzata del tag a partire dal nome, con i seguenti criteri:
     * <ul>
     *     <li>Il nome viene convertito in minuscolo;</li>
     *     <li>Le lettere accentate vengono convertite in lettere non accentate.</li>
     * </ul>
     * @param name il nome del tag
     * @return la chiave normalizzata del tag
     * @see TagValidator#normalize(String)
     */
    public static String key(String name){
        return Normalizer.normalize(
                        TagValidator.normalize(name)
                                .toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("[\\u0300-\\u036f]", "");
    }
}
