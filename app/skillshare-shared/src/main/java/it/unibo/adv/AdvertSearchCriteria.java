package it.unibo.adv;

import it.unibo.skill.Tag;
import it.unibo.skill.TagValidator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class AdvertSearchCriteria {

    private final String titleQuery;
    private final List<String> taughtSkills;
    private final List<String> requestedSkills;
    private final Weekday day;
    private final Integer startMinute;
    private final Integer endMinute;

    public AdvertSearchCriteria(String titleQuery, List<Tag> taughtSkills, List<Tag> requestedSkills, Weekday day, Integer startMinute, Integer endMinute) {
        this.titleQuery = titleQuery == null ? "" : titleQuery.trim();

        this.taughtSkills = normalizeTags(taughtSkills);
        this.requestedSkills = normalizeTags(requestedSkills);

        this.day = day;

        if ((startMinute == null) != (endMinute == null)) {
            throw new IllegalArgumentException("Specificare entrambi gli estremi della fascia oraria");
        }

        if (startMinute != null) {
            if (startMinute < 0 || endMinute > 24 * 60 || startMinute >= endMinute) {
                throw new IllegalArgumentException("Intervallo orario non valido");
            }
        }

        this.startMinute = startMinute;
        this.endMinute = endMinute;
    }

    public static AdvertSearchCriteria empty() {
        return new AdvertSearchCriteria("", List.of(), List.of(), null, null, null);
    }

    private static List<String> normalizeTags(List<Tag> tags) {
        if (tags == null || tags.isEmpty()) {
            return List.of();
        }

        List<String> normalized = new ArrayList<>();

        for (Tag tag : tags) {
            if (tag == null || tag.getName() == null) {
                throw new IllegalArgumentException("Tag non valido");
            }

            String key = TagValidator.key(tag.getName());

            if (key.isEmpty()) {
                throw new IllegalArgumentException("Tag vuoto");
            }

            if (!normalized.contains(key)) {
                normalized.add(key);
            }
        }

        return Collections.unmodifiableList(normalized);
    }

    public String getTitleQuery() {
        return titleQuery;
    }

    public List<String> getTaughtSkills() {
        return taughtSkills;
    }

    public List<String> getRequestedSkills() {
        return requestedSkills;
    }

    public Weekday getDay() {
        return day;
    }

    public Integer getStartMinute() {
        return startMinute;
    }

    public Integer getEndMinute() {
        return endMinute;
    }
}
