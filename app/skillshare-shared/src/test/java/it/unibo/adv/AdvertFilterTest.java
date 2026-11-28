package it.unibo.adv;

import it.unibo.skill.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AdvertFilterTest {

    private static Advert advert(String title, List<String> taught, List<String> requested, TimeSlot... slots) {
        Advert advert = new Advert();
        advert.setTitle(title);
        advert.setTaughtSkills(toTags(taught));
        advert.setRequestedSkills(toTags(requested));
        advert.setAvailability(List.of(slots));
        return advert;
    }

    private static List<Tag> toTags(List<String> names) {
        return names.stream().map(Tag::new).toList();
    }

    private static AdvertSearchCriteria criteria(String title, List<String> taught, List<String> requested, Weekday day, Integer start, Integer end) {
        return new AdvertSearchCriteria(title, toTags(taught), toTags(requested), day, start, end);
    }

    private static TimeSlot slot(Weekday day, int start, int end) {
        return new TimeSlot(day, start, end);
    }

    @Test
    void emptyCriteria_returnsAllAdvertsInOriginalOrder() {
        Advert first = advert("Java", List.of(), List.of());
        Advert second = advert("Python", List.of(), List.of());
        Advert third = advert("Cucina", List.of(), List.of());

        List<Advert> source = new ArrayList<>(List.of(first, second, third));

        List<Advert> result = AdvertFilter.filter(source, AdvertSearchCriteria.empty());

        assertEquals(List.of(first, second, third), result);
        assertEquals(3, source.size());
        assertNotSame(source, result);
    }

    @Test
    void titleSearch_matchesAllWordsRegardlessOfOrder() {
        Advert java = advert("Corso base di Java", List.of(), List.of());

        Advert python = advert("Corso base di Python", List.of(), List.of());

        List<Advert> result = AdvertFilter.filter(List.of(java, python), criteria("JAVA corso", List.of(), List.of(), null, null, null));

        assertEquals(List.of(java), result);
    }

    @Test
    void titleSearch_requiresWholeWords() {
        Advert java = advert("Corso di Java", List.of(), List.of());

        Advert javascript = advert("Corso di JavaScript", List.of(), List.of());

        List<Advert> result = AdvertFilter.filter(List.of(java, javascript), criteria("java", List.of(), List.of(), null, null, null));

        assertEquals(List.of(java), result);
    }

    @Test
    void titleSearch_ignoresAccentsAndCase() {
        Advert coffee = advert("Corso di Caffè", List.of(), List.of());

        List<Advert> result = AdvertFilter.filter(List.of(coffee), criteria("CAFFE", List.of(), List.of(), null, null, null));

        assertEquals(List.of(coffee), result);
    }

    @Test
    void titleSearch_ignoresWordRepetitionsAndExtraSpaces() {
        Advert java = advert("Corso di Java", List.of(), List.of());

        List<Advert> result = AdvertFilter.filter(List.of(java), criteria("  java   java   CORSO  ", List.of(), List.of(), null, null, null));

        assertEquals(List.of(java), result);
    }

    @Test
    void titleSearch_doesNotSearchDescription() {
        Advert python = advert("Lezioni di Python", List.of(), List.of());

        python.setDescription("Corso di Java disponibile");

        List<Advert> result = AdvertFilter.filter(List.of(python), criteria("java", List.of(), List.of(), null, null, null));

        assertTrue(result.isEmpty());
    }

    @Test
    void taughtSkills_usesOrBetweenSelectedTags() {
        Advert java = advert("A", List.of("Java"), List.of());
        Advert python = advert("B", List.of("Python"), List.of());
        Advert cooking = advert("C", List.of("Cucina"), List.of());

        List<Advert> result = AdvertFilter.filter(List.of(java, python, cooking), criteria("", List.of("Java", "Python"), List.of(), null, null, null));

        assertEquals(List.of(java, python), result);
    }

    @Test
    void requestedSkills_usesOrBetweenSelectedTags() {
        Advert english = advert("A", List.of(), List.of("Inglese"));
        Advert guitar = advert("B", List.of(), List.of("Chitarra"));
        Advert french = advert("C", List.of(), List.of("Francese"));

        List<Advert> result = AdvertFilter.filter(List.of(english, guitar, french), criteria("", List.of(), List.of("Inglese", "Chitarra"), null, null, null));

        assertEquals(List.of(english, guitar), result);
    }

    @Test
    void tagSearch_ignoresCaseAndAccents() {
        Advert advert = advert("Lezioni", List.of("Francese"), List.of("Caffè"));

        List<Advert> result = AdvertFilter.filter(List.of(advert), criteria("", List.of("FRANCESE"), List.of("CAFFE"), null, null, null));

        assertEquals(List.of(advert), result);
    }

    @Test
    void differentFilters_useAnd() {
        Advert matching = advert("Corso di Java", List.of("Java"), List.of("Inglese"), slot(Weekday.MONDAY, 15 * 60, 18 * 60));

        Advert wrongSkill = advert("Corso di Java", List.of("Python"), List.of("Inglese"), slot(Weekday.MONDAY, 15 * 60, 18 * 60));

        Advert wrongDay = advert("Corso di Java", List.of("Java"), List.of("Inglese"), slot(Weekday.TUESDAY, 15 * 60, 18 * 60));

        List<Advert> result = AdvertFilter.filter(List.of(matching, wrongSkill, wrongDay), criteria("java", List.of("Java"), List.of("Inglese"), Weekday.MONDAY, 16 * 60, 17 * 60));

        assertEquals(List.of(matching), result);
    }

    @Test
    void dayFilter_matchesCorrectDay() {
        Advert monday = advert("A", List.of(), List.of(), slot(Weekday.MONDAY, 9 * 60, 11 * 60));

        Advert tuesday = advert("B", List.of(), List.of(), slot(Weekday.TUESDAY, 9 * 60, 11 * 60));

        List<Advert> result = AdvertFilter.filter(List.of(monday, tuesday), criteria("", List.of(), List.of(), Weekday.TUESDAY, null, null));

        assertEquals(List.of(tuesday), result);
    }

    @Test
    void timeFilter_matchesOverlappingIntervals() {
        Advert overlapping = advert("A", List.of(), List.of(), slot(Weekday.MONDAY, 15 * 60, 18 * 60));

        Advert notOverlapping = advert("B", List.of(), List.of(), slot(Weekday.MONDAY, 9 * 60, 11 * 60));

        List<Advert> result = AdvertFilter.filter(List.of(overlapping, notOverlapping), criteria("", List.of(), List.of(), null, 16 * 60, 19 * 60));

        assertEquals(List.of(overlapping), result);
    }

    @Test
    void timeFilter_doesNotMatchAdjacentIntervals() {
        Advert advert = advert("A", List.of(), List.of(), slot(Weekday.MONDAY, 9 * 60, 11 * 60));

        List<Advert> result = AdvertFilter.filter(List.of(advert), criteria("", List.of(), List.of(), null, 11 * 60, 12 * 60));

        assertTrue(result.isEmpty());
    }

    @Test
    void dayAndTime_mustMatchSameSlot() {
        Advert advert = advert("A", List.of(), List.of(), slot(Weekday.MONDAY, 9 * 60, 10 * 60), slot(Weekday.TUESDAY, 15 * 60, 16 * 60));

        List<Advert> result = AdvertFilter.filter(List.of(advert), criteria("", List.of(), List.of(), Weekday.MONDAY, 15 * 60, 16 * 60));

        assertTrue(result.isEmpty());
    }

    @Test
    void noMatchingAdverts_returnsEmptyList() {
        Advert java = advert("Corso di Java", List.of("Java"), List.of("Inglese"));

        List<Advert> result = AdvertFilter.filter(List.of(java), criteria("python", List.of(), List.of(), null, null, null));

        assertTrue(result.isEmpty());
    }

    @Test
    void filtering_preservesSourceList() {
        Advert java = advert("Java", List.of(), List.of());
        Advert python = advert("Python", List.of(), List.of());

        List<Advert> source = new ArrayList<>(List.of(java, python));

        AdvertFilter.filter(source, criteria("java", List.of(), List.of(), null, null, null));

        assertEquals(List.of(java, python), source);
    }

    @Test
    void filter_rejectsNullArguments() {
        assertThrows(IllegalArgumentException.class, () -> AdvertFilter.filter(null, AdvertSearchCriteria.empty()));

        assertThrows(IllegalArgumentException.class, () -> AdvertFilter.filter(List.of(), null));
    }
}
