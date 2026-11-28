package it.unibo.adv;

import it.unibo.skill.Tag;
import it.unibo.skill.TagValidator;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class AdvertFilter {

    private AdvertFilter() {
        // Classe di utilità: non deve essere istanziata.
    }

    /**
     * Filtra gli annunci rispettando tutti i criteri attivi e mantenendo l'ordine originale.
     */
    public static List<Advert> filter(List<Advert> adverts, AdvertSearchCriteria criteria) {
        if (adverts == null || criteria == null) {
            throw new IllegalArgumentException("Annunci o criteri null");
        }

        Set<String> queryWords = words(criteria.getTitleQuery());
        List<Advert> result = new ArrayList<>();

        for (Advert advert : adverts) {
            if (advert == null) {
                continue;
            }

            if (!matchesTitle(advert, queryWords)) {
                continue;
            }

            if (!matchesTags(advert.getTaughtSkills(), criteria.getTaughtSkills())) {
                continue;
            }

            if (!matchesTags(advert.getRequestedSkills(), criteria.getRequestedSkills())) {
                continue;
            }

            if (!matchesAvailability(advert, criteria)) {
                continue;
            }

            result.add(advert);
        }

        return result;
    }

    /**
     * Ogni parola cercata deve essere presente nel titolo come parola intera, indipendentemente dall'ordine.
     */
    private static boolean matchesTitle(Advert advert, Set<String> queryWords) {
        if (queryWords.isEmpty()) {
            return true;
        }

        Set<String> titleWords = words(advert.getTitle());
        return titleWords.containsAll(queryWords);
    }

    /**
     * Divide un testo in parole normalizzate. Ignora maiuscole e accenti.
     */
    private static Set<String> words(String text) {
        Set<String> result = new HashSet<>();

        if (text == null || text.isBlank()) {
            return result;
        }

        String normalized = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);

        StringBuilder currentWord = new StringBuilder();

        for (int i = 0; i < normalized.length(); i++) {
            char character = normalized.charAt(i);

            // Elimina i segni diacritici prodotti dalla normalizzazione.
            if (character >= '\u0300' && character <= '\u036F') {
                continue;
            }

            if (isWordCharacter(character)) {
                currentWord.append(character);
            } else if (currentWord.length() > 0) {
                result.add(currentWord.toString());
                currentWord.setLength(0);
            }
        }

        if (currentWord.length() > 0) {
            result.add(currentWord.toString());
        }

        return result;
    }

    /**
     * Riconosce lettere latine e cifre senza utilizzare espressioni regolari o Character.isLetterOrDigit().
     */
    private static boolean isWordCharacter(char character) {
        return (character >= 'a' && character <= 'z') || (character >= '0' && character <= '9') || (character >= '\u00E0' && character <= '\u00FF');
    }

    /**
     * OR tra i tag selezionati dello stesso gruppo. Un gruppo vuoto non applica alcun filtro.
     */
    private static boolean matchesTags(List<Tag> advertTags, List<String> selectedKeys) {
        if (selectedKeys.isEmpty()) {
            return true;
        }

        if (advertTags == null || advertTags.isEmpty()) {
            return false;
        }

        for (Tag tag : advertTags) {
            if (tag != null && tag.getName() != null && selectedKeys.contains(TagValidator.key(tag.getName()))) {
                return true;
            }
        }

        return false;
    }

    /**
     * Cerca una singola fascia che soddisfi sia il giorno sia l'eventuale intervallo orario.
     */
    private static boolean matchesAvailability(Advert advert, AdvertSearchCriteria criteria) {
        Weekday day = criteria.getDay();
        Integer start = criteria.getStartMinute();
        Integer end = criteria.getEndMinute();

        if (day == null && start == null) {
            return true;
        }

        List<TimeSlot> slots = advert.getAvailability();

        if (slots == null || slots.isEmpty()) {
            return false;
        }

        for (TimeSlot slot : slots) {
            if (slot == null) {
                continue;
            }

            if (day != null && slot.getDay() != day) {
                continue;
            }

            if (start != null && !(slot.getStartTime() < end && start < slot.getEndTime())) {
                continue;
            }

            return true;
        }

        return false;
    }
}
