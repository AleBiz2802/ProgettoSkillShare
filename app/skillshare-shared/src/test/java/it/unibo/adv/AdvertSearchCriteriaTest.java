package it.unibo.adv;

import it.unibo.skill.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AdvertSearchCriteriaTest {

    @Test
    void empty_hasNoActiveFilters() {
        AdvertSearchCriteria criteria = AdvertSearchCriteria.empty();

        assertEquals("", criteria.getTitleQuery());
        assertTrue(criteria.getTaughtSkills().isEmpty());
        assertTrue(criteria.getRequestedSkills().isEmpty());
        assertNull(criteria.getDay());
        assertNull(criteria.getStartMinute());
        assertNull(criteria.getEndMinute());
    }

    @Test
    void constructor_storesAllCriteria() {
        AdvertSearchCriteria criteria = new AdvertSearchCriteria("  corso Java  ", List.of(new Tag("Java")), List.of(new Tag("Inglese")), Weekday.MONDAY, 9 * 60, 12 * 60);

        assertEquals("corso Java", criteria.getTitleQuery());
        assertEquals(List.of("java"), criteria.getTaughtSkills());
        assertEquals(List.of("inglese"), criteria.getRequestedSkills());
        assertEquals(Weekday.MONDAY, criteria.getDay());
        assertEquals(540, criteria.getStartMinute());
        assertEquals(720, criteria.getEndMinute());
    }

    @Test
    void constructor_nullFiltersAreInactive() {
        AdvertSearchCriteria criteria = new AdvertSearchCriteria(null, null, null, null, null, null);

        assertEquals("", criteria.getTitleQuery());
        assertTrue(criteria.getTaughtSkills().isEmpty());
        assertTrue(criteria.getRequestedSkills().isEmpty());
        assertNull(criteria.getDay());
    }

    @Test
    void constructor_normalizesAndDeduplicatesTags() {
        AdvertSearchCriteria criteria = new AdvertSearchCriteria("", List.of(new Tag(" JAVA "), new Tag("java"), new Tag("Caffè"), new Tag("CAFFE")), List.of(), null, null, null);

        assertEquals(List.of("java", "caffe"), criteria.getTaughtSkills());
    }

    @Test
    void constructor_copiesTagsAndProtectsAgainstMutations() {
        Tag javaTag = new Tag("Java");
        List<Tag> selectedTags = new ArrayList<>();
        selectedTags.add(javaTag);

        AdvertSearchCriteria criteria = new AdvertSearchCriteria("", selectedTags, List.of(), null, null, null);

        javaTag.setName("Python");
        selectedTags.add(new Tag("Inglese"));

        assertEquals(List.of("java"), criteria.getTaughtSkills());

        assertThrows(UnsupportedOperationException.class, () -> criteria.getTaughtSkills().add("python"));
    }

    @Test
    void constructor_acceptsDayWithoutTimeInterval() {
        AdvertSearchCriteria criteria = new AdvertSearchCriteria("", List.of(), List.of(), Weekday.TUESDAY, null, null);

        assertEquals(Weekday.TUESDAY, criteria.getDay());
        assertNull(criteria.getStartMinute());
        assertNull(criteria.getEndMinute());
    }

    @Test
    void constructor_acceptsTimeIntervalWithoutDay() {
        AdvertSearchCriteria criteria = new AdvertSearchCriteria("", List.of(), List.of(), null, 12 * 60, 15 * 60 + 30);

        assertNull(criteria.getDay());
        assertEquals(720, criteria.getStartMinute());
        assertEquals(930, criteria.getEndMinute());
    }

    @Test
    void constructor_acceptsBoundaryTimes() {
        AdvertSearchCriteria criteria = new AdvertSearchCriteria("", List.of(), List.of(), null, 0, 24 * 60);

        assertEquals(0, criteria.getStartMinute());
        assertEquals(1440, criteria.getEndMinute());
    }

    @Test
    void constructor_rejectsIncompleteTimeInterval() {
        assertThrows(IllegalArgumentException.class, () -> new AdvertSearchCriteria("", List.of(), List.of(), null, 600, null));

        assertThrows(IllegalArgumentException.class, () -> new AdvertSearchCriteria("", List.of(), List.of(), null, null, 720));
    }

    @Test
    void constructor_rejectsInvalidTimeIntervals() {
        int[][] invalidIntervals = {{-1, 600}, {600, 600}, {720, 600}, {600, 1441}, {-10, 1500}};

        for (int[] interval : invalidIntervals) {
            assertThrows(IllegalArgumentException.class, () -> new AdvertSearchCriteria("", List.of(), List.of(), null, interval[0], interval[1]));
        }
    }

    @Test
    void constructor_rejectsInvalidTags() {
        assertThrows(IllegalArgumentException.class, () -> new AdvertSearchCriteria("", java.util.Arrays.asList((Tag) null), List.of(), null, null, null));

        assertThrows(IllegalArgumentException.class, () -> new AdvertSearchCriteria("", List.of(new Tag("   ")), List.of(), null, null, null));
    }
}
