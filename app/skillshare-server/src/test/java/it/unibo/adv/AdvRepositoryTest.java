package it.unibo.adv;

import it.unibo.database.DatabaseCore;
import it.unibo.skill.Tag;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AdvRepositoryTest {
    private AdvRepository repository;
    private static final String AUTHOR = "autore";

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        repository = new AdvRepository();
    }

    @AfterEach
    void clear() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    private static Advert advert(String id, String author, long publicationMillis) {
        Advert advert = new Advert();
        advert.setId(id);
        advert.setAuthor(author);
        advert.setTitle("Ripetizioni");
        advert.setPublicationDate(new Date(publicationMillis));
        return advert;
    }

    private static List<String> getAllId(List<Advert> adverts) {
        return adverts.stream().map(Advert::getId).toList();
    }

    @Test
    void saveAdvert_twoAdverts_eachIsFoundByItsOwnId() {
        repository.saveAdvert(advert("id-1", AUTHOR, 1000));
        repository.saveAdvert(advert("id-2", AUTHOR, 2000));

        assertEquals(new Date(1000), repository.searchAdvertById("id-1").getPublicationDate());
        assertEquals(new Date(2000), repository.searchAdvertById("id-2").getPublicationDate());
    }

    @Test
    void saveAdvert_sameTitleAndAuthor_keepsBoth() {
        repository.saveAdvert(advert("id-1", AUTHOR, 1000));
        repository.saveAdvert(advert("id-2", AUTHOR, 2000));

        assertEquals(2, repository.getAdvertsByAuthor(AUTHOR).size());
    }

    @Test
    void saveAdvert_nullAdvert_throwsIAE() {
        assertThrows(IllegalArgumentException.class, () -> repository.saveAdvert(null));
    }

    @Test
    void saveAdvert_missingId_throwsIAEAndSavesNothing() {                              // qui
        assertThrows(IllegalArgumentException.class, () -> repository.saveAdvert(advert(null, AUTHOR, 1000)));
        assertThrows(IllegalArgumentException.class, () -> repository.saveAdvert(advert("  ", AUTHOR, 1000)));
        assertTrue(repository.advs().isEmpty());
    }

    @Test
    void searchAdvertById_unknownId_returnsNull() {
        repository.saveAdvert(advert("id-1", AUTHOR, 1000));

        assertNull(repository.searchAdvertById("id-diverso"));
    }

    @Test
    void searchAdvertById_nullId_returnsNull() {
        assertNull(repository.searchAdvertById(null));
    }

    @Test
    void getAdvertsByAuthor_severalAdverts_returnsMostRecentFirst() {
        repository.saveAdvert(advert("old", AUTHOR, 1000));
        repository.saveAdvert(advert("newest", AUTHOR, 3000));
        repository.saveAdvert(advert("middle", AUTHOR, 2000));
        assertEquals(List.of("newest", "middle", "old"), getAllId(repository.getAdvertsByAuthor(AUTHOR)));
    }

    @Test
    void getAdvertsByAuthor_authorWithoutAdverts_returnsEmptyList() {
        repository.saveAdvert(advert("id-1", AUTHOR, 1000));

        assertTrue(repository.getAdvertsByAuthor("autore senza annunci").isEmpty());
    }

    @Test
    void getAdvertsByAuthor_nullUsername_returnsEmptyList() {
        repository.saveAdvert(advert("id-1", AUTHOR, 1000));

        assertTrue(repository.getAdvertsByAuthor(null).isEmpty());
    }

    @Test
    void removeAdvertFailedTest() {
        assertThrows(IllegalArgumentException.class, () -> repository.removeAdvert(new Advert()));
    }

    @Test
    void removeAdvertConfirmedTest() {
        Advert original = advert("old", AUTHOR, 1000);
        repository.saveAdvert(original);

        repository.removeAdvert(original);

        Advert removed = repository.advs().get("old");

        assertNotNull(removed);
        assertEquals(AdvertStatus.REMOVED, removed.getStatus());
        assertEquals("old", removed.getId());
        assertEquals(AUTHOR, removed.getAuthor());
        assertEquals("Ripetizioni", removed.getTitle());
        assertEquals(new Date(1000), removed.getPublicationDate());
    }

    @Test
    void removedAdvert_isExcludedFromReadOperations() {
        Advert removed = advert("id-1", AUTHOR, 1000);
        removed.setTaughtSkills(List.of(new Tag("Java")));

        Advert published = advert("id-2", AUTHOR, 2000);
        published.setTaughtSkills(List.of(new Tag("Java")));

        repository.saveAdvert(removed);
        repository.saveAdvert(published);

        repository.removeAdvert(removed);

        assertNull(repository.searchAdvertById("id-1"));
        assertNotNull(repository.searchAdvertById("id-2"));

        assertEquals(List.of("id-2"), getAllId(repository.getAdvertsByAuthor(AUTHOR)));

        assertEquals(List.of("id-2"), getAllId(repository.getAdvertsUsingTag(new Tag("Java"), AUTHOR)));

        assertEquals(List.of("id-2"), getAllId(repository.retrieveAdverts()));
    }

    @Test
    void searchAnyAdvertById_removedAdvert_returnsRemovedAdvert() {
        repository.saveAdvert(advert("id-1", AUTHOR, 1000));
        repository.removeAdvert(advert("id-1", AUTHOR, 1000));
        Advert found = repository.searchAnyAdvertById("id-1");

        assertNotNull(found);
        assertEquals(AdvertStatus.REMOVED, found.getStatus());
    }

    @Test
    void searchAnyAdvertById_publishedAdvert_returnsAdvert() {
        repository.saveAdvert(advert("id-1", AUTHOR, 1000));

        assertEquals("id-1", repository.searchAnyAdvertById("id-1").getId());
    }

    @Test
    void searchAnyAdvertById_unknownOrNullId_returnsNull() {
        assertNull(repository.searchAnyAdvertById("unknown"));
        assertNull(repository.searchAnyAdvertById(null));
    }

    @Test
    void removeAdvert_alreadyRemoved_throwsIAE() {
        Advert adv = advert("id-1", AUTHOR, 1000);
        repository.saveAdvert(adv);

        repository.removeAdvert(adv);

        assertThrows(IllegalArgumentException.class, () -> repository.removeAdvert(adv));
    }

    @Test
    void removeAdvert_unknownId_throwsIAE() {
        Advert adv = advert("unknown", AUTHOR, 1000);

        assertThrows(IllegalArgumentException.class, () -> repository.removeAdvert(adv));
    }

    @Test
    void saveAdvert_existingId_replacesAdvert() {
        Advert original = advert("id-1", AUTHOR, 1000);
        repository.saveAdvert(original);

        Advert modified = advert("id-1", AUTHOR, 1000);
        modified.setTitle("Nuovo titolo");

        repository.saveAdvert(modified);

        assertEquals("Nuovo titolo", repository.searchAdvertById("id-1").getTitle());

        assertEquals(1, repository.getAdvertsByAuthor(AUTHOR).size());
    }

    @Test
    void saveAdvert_rollbackRestoresOriginal() {
        repository.saveAdvert(advert("id-1", AUTHOR, 1000));
        DatabaseCore.commit();

        Advert modified = advert("id-1", AUTHOR, 1000);
        modified.setTitle("Nuovo titolo");

        repository.saveAdvert(modified);
        DatabaseCore.getDB().rollback();

        assertEquals("Ripetizioni", repository.searchAdvertById("id-1").getTitle());
    }

    @Test
    void getAdvertsUsingTag_tagUsed_returnsMatchingAdverts() {
        Advert adv1 = advert("id-1", AUTHOR, 1000);
        adv1.setTaughtSkills(List.of(new Tag("Java")));

        Advert adv2 = advert("id-2", AUTHOR, 2000);
        adv2.setTaughtSkills(List.of(new Tag("Python")));

        repository.saveAdvert(adv1);
        repository.saveAdvert(adv2);

        List<Advert> result = repository.getAdvertsUsingTag(new Tag("Java"), AUTHOR);

        assertEquals(List.of("id-1"), getAllId(result));
    }

    @Test
    void getAdvertsUsingTag_equivalentTag_returnsMatchingAdvert() {
        Advert adv = advert("id-1", AUTHOR, 1000);
        adv.setTaughtSkills(List.of(new Tag("Caffè")));

        repository.saveAdvert(adv);

        List<Advert> result = repository.getAdvertsUsingTag(new Tag("CAFFE"), AUTHOR);

        assertEquals(List.of("id-1"), getAllId(result));
    }

    @Test
    void getAdvertsUsingTag_otherAuthor_excluded() {
        Advert ownAdvert = advert("id-1", AUTHOR, 1000);
        ownAdvert.setTaughtSkills(List.of(new Tag("Java")));

        Advert otherAdvert = advert("id-2", "altroUtente", 2000);
        otherAdvert.setTaughtSkills(List.of(new Tag("Java")));

        repository.saveAdvert(ownAdvert);
        repository.saveAdvert(otherAdvert);

        List<Advert> result = repository.getAdvertsUsingTag(new Tag("Java"), AUTHOR);

        assertEquals(List.of("id-1"), getAllId(result));
    }

    @Test
    void getAdvertsUsingTag_tagOnlyRequested_returnsEmptyList() {
        Advert adv = advert("id-1", AUTHOR, 1000);

        adv.setTaughtSkills(List.of(new Tag("Python")));
        adv.setRequestedSkills(List.of(new Tag("Java")));

        repository.saveAdvert(adv);

        List<Advert> result = repository.getAdvertsUsingTag(new Tag("Java"), AUTHOR);

        assertTrue(result.isEmpty());
    }

    @Test
    void retrieveAdvertsTestConfirmed() {
        ArrayList<Advert> list = new ArrayList<Advert>();
        list.add(advert("id-1", AUTHOR, 1000));
        list.add(advert("id-2", AUTHOR, 1000));
        list.add(advert("id-3", AUTHOR, 1000));
        for (Advert element : list) {
            repository.saveAdvert(element);
        }
        assertEquals(3, repository.retrieveAdverts().size());
    }

    @Test
    void retrieveAdvertsTestFailed() {
        ArrayList<Advert> list = new ArrayList<Advert>();
        list.add(advert("id-1", AUTHOR, 1000));
        list.add(advert("id-2", AUTHOR, 1000));
        list.add(advert("id-3", AUTHOR, 1000));
        for (Advert element : list) {
            repository.saveAdvert(element);
        }
        assertNotEquals(0, repository.retrieveAdverts().size());
    }

    @Test
    void getAdvertsByAuthor_multipleAuthors_returnsOnlyRequestedAuthor() {
        repository.saveAdvert(advert("id-1", AUTHOR, 1000));
        repository.saveAdvert(advert("id-2", "otherAuthor", 2000));
        repository.saveAdvert(advert("id-3", AUTHOR, 3000));

        List<Advert> result = repository.getAdvertsByAuthor(AUTHOR);

        assertEquals(List.of("id-3", "id-1"), getAllId(result));
        assertTrue(result.stream().allMatch(adv -> AUTHOR.equals(adv.getAuthor())));
    }
    @Test
    void getAllAdvertsByAuthor_includesRemovedAdverts() {

        Advert published = advert("id-1", AUTHOR, 1000);
        Advert removed = advert("id-2", AUTHOR, 2000);

        repository.saveAdvert(published);
        repository.saveAdvert(removed);

        repository.removeAdvert(removed);

        List<Advert> result =
                repository.getAllAdvertsByAuthor(AUTHOR);

        assertEquals(2, result.size());

        assertTrue(getAllId(result).contains("id-1"));
        assertTrue(getAllId(result).contains("id-2"));
    }
    @Test
    void getAllAdvertsByAuthor_excludesOtherAuthors() {

        repository.saveAdvert(
                advert("id-1", AUTHOR, 1000)
        );

        repository.saveAdvert(
                advert("id-2", "altroAutore", 2000)
        );

        assertEquals(
                List.of("id-1"),
                getAllId(repository.getAllAdvertsByAuthor(AUTHOR))
        );
    }
    @Test
    void getAllAdvertsByAuthor_noAdverts_returnsEmptyList() {

        repository.saveAdvert(
                advert("id-1", "altroAutore", 1000)
        );

        assertTrue(
                repository.getAllAdvertsByAuthor(AUTHOR).isEmpty()
        );
    }
    @Test
    void getAllAdvertsByAuthor_nullUsername_returnsEmptyList() {

        repository.saveAdvert(
                advert("id-1", AUTHOR, 1000)
        );

        assertTrue(
                repository.getAllAdvertsByAuthor(null).isEmpty()
        );
    }
}
