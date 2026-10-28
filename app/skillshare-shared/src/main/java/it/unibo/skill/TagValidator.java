package it.unibo.skill;

import java.text.Normalizer;
import java.util.Locale;

/** Classe utilizzato per fare varie verifiche sulle tag inserite */
public class TagValidator {

    String normalize(String name){
        return name.trim().replaceAll("\\s+", " ");
    }

    String key(String name){
        String normalized =  normalize(name).toLowerCase(Locale.ROOT);
        return Normalizer.normalize(normalized, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
    
    boolean areEquivalent(String nameA, String nameB){
        return nameA.equals(nameB);
    }

    TagError validateTag(String name){
        String nameToCheck = normalize(name);
        if(!nameToCheck.matches("[A-Za-zÀ-ÅÇ-ÖØ-åç-öø-ÿŸ ]*")){
            return TagError.INVALID_CHARACTERS;
        }
        else if(nameToCheck.length()<3 || nameToCheck == null){
            return TagError.TOO_SHORT;
        }
        else{
            return null;
        }
    }
}
