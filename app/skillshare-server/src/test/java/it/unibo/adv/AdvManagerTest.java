package it.unibo.adv;

import it.unibo.database.DatabaseCore;
import it.unibo.database.DatabaseTransactionRunner;
import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import it.unibo.profile.UserRepository;
import it.unibo.profile.StoredUser;
import it.unibo.profile.User;
import it.unibo.skill.Tag;
import it.unibo.skill.TagRepository;
import it.unibo.exchange.ExchangeRequestRepository;
import it.unibo.exchange.ExchangeRequest;
import it.unibo.exchange.ExchangeRequestStatus;
import it.unibo.exchange.ExchangeRequestUpdate;
import it.unibo.exchange.UpdateAuthor;
import it.unibo.exchange.UpdateReason;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AdvManagerTest {
    private static final String MAIL = "a@b.it";
    private static final String USERNAME = "username";
    private static final String STUDENT = "student";
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
    private static final Date NOW_DATE = new Date(CLOCK.millis());
    private static final Date SENT_AT = new Date(1000);

    private AdvRepository adverts;
    private TagRepository catalog;
    private AdvManager manager;
    private UserRepository users;
    private ExchangeRequestRepository exchangeRequests;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        adverts = new AdvRepository();
        catalog = new TagRepository();
        users = new UserRepository();
        exchangeRequests = new ExchangeRequestRepository();
        manager = new AdvManager(adverts, users, catalog, exchangeRequests, new DatabaseTransactionRunner(), CLOCK);

        registerUser(users, MAIL, USERNAME, "Matematica", "Fisica");
        registerUser(users, "student@b.it", STUDENT, "Cucina", "Giardinaggio");
        DatabaseCore.commit();
    }

    @AfterEach
    void clear() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    /**
     * Restituisce i nomi dei tag del catalogo che iniziano con il prefisso specificato.
     * @param prefix prefisso da cercare
     * @return i nomi dei tag del catalogo che iniziano con il prefisso specificato
     */
    private List<String> catalogNames(String prefix) {
        return catalog.suggest(prefix, List.of()).stream().map(Tag::getName).toList();
    }

    private static void registerUser(UserRepository users, String mail, String username, String... tagNames) {
        User profile = new User(mail);
        profile.setUsername(username);
        users.save(new StoredUser(profile, "pwdHash"));

        List<Tag> tags = new java.util.ArrayList<>();
        for (String tagName : tagNames) {
            tags.add(new Tag(tagName));
        }
        users.updateProfile(mail, "", tags);
    }

    private static Advert compliantAdvert() {
        Advert advert = new Advert();
        advert.setTitle("Ripetizioni");
        advert.setDescription("Analisi 1");
        advert.setTaughtSkills(List.of(new Tag("Matematica")));
        advert.setRequestedSkills(List.of(new Tag("Cucina")));
        advert.setAvailability(List.of(new TimeSlot(Weekday.MONDAY, 15 * 60, 18 * 60)));
        return advert;
    }

    // Il manager può annullare la transazione: l'annuncio di partenza va confermato prima
    private void commitAdvert(Advert advert) {
        adverts.saveAdvert(advert);
        DatabaseCore.commit();
    }

    private static Advert storedAdvert(String id, String author, Date publicationDate) {
        Advert advert = compliantAdvert();
        advert.setId(id);
        advert.setAuthor(author);
        advert.setPublicationDate(publicationDate);
        return advert;
    }

    @Test
    void publish_idAuthorAndDateSetByClient_savesServerAssignedValues() throws Exception {
        Advert advert = compliantAdvert();
        advert.setId("client-id");
        advert.setAuthor("autore");
        advert.setPublicationDate(new Date(0));
        advert.setStatus(AdvertStatus.REMOVED);
        Date beforePublishing = new Date();
        Advert saved = manager.publish(advert, MAIL);
        assertNotEquals("client-id", saved.getId());  // L'annuncio salvato non ha questo id

        Advert stored = adverts.searchAdvertById(saved.getId());
        assertEquals(USERNAME, stored.getAuthor());
        assertFalse(stored.getPublicationDate().before(beforePublishing));
        assertEquals(AdvertStatus.PUBLISHED, saved.getStatus());
        assertEquals(AdvertStatus.PUBLISHED, stored.getStatus());
    }
    @Test
    void publish_profileWithoutTags_throwsAdvExceptionAndSavesNothing() {
        registerUser(new UserRepository(), "luca@email.it", "luca.v");
        AdvException thrown = assertThrows(AdvException.class, () -> manager.publish(compliantAdvert(), "luca@email.it"));

        assertEquals(List.of(AdvError.NO_PROFILE_TAGS), thrown.getErrors());
        assertTrue(adverts.advs().isEmpty());       // Nessun annuncio salvato
        assertTrue(catalogNames("Cuc").isEmpty());
    }

    @Test
    void publish_missingRequiredFields_throwsAdvExceptionWithAllErrorsAndSavesNothing() {
        Advert advert = new Advert();
        advert.setDescription("Solo la descrizione");
        AdvException thrown = assertThrows(AdvException.class, () -> manager.publish(advert, MAIL));

        assertEquals(List.of(AdvError.TITLE_MISSING, AdvError.TAUGHT_SKILLS_MISSING, AdvError.REQUESTED_SKILLS_MISSING, AdvError.AVAILABILITY_MISSING), thrown.getErrors());
        assertTrue(adverts.advs().isEmpty());       // Nessun annuncio salvato
    }
    @Test
    void publish_rejectedAdvert_createsNoTagInCatalog() {
        Advert advert = compliantAdvert();
        advert.setTitle("  ");  // titolo non conforme
        advert.setRequestedSkills(List.of(new Tag("Cucina"), new Tag("Chitarra")));

        assertThrows(AdvException.class, () -> manager.publish(advert, MAIL));
        assertTrue(catalogNames("c").isEmpty());
    }
    @Test
    void getUserAdverts_userWithAdverts_returnsOnlyHisAdvertsFromMostRecent() throws Exception {
        commitAdvert(storedAdvert("old", USERNAME, new Date(1000)));
        commitAdvert(storedAdvert("new", USERNAME, new Date(3000)));
        commitAdvert(storedAdvert("middle", USERNAME, new Date(2000)));
        commitAdvert(storedAdvert("other", "altroAutore", new Date(4000)));
        assertEquals(List.of("new", "middle", "old"), manager.getUserAdverts(MAIL)
                .stream()
                .map(Advert::getId)
                .toList());
    }

    @Test
    void getUserAdverts_userWithoutAdverts_returnsEmptyList() throws Exception {
        commitAdvert(storedAdvert("other", "altroAutore", new Date(1000)));
        assertTrue(manager.getUserAdverts(MAIL).isEmpty());
    }

    @Test
    void getUserAdverts_unknownUser_throwsNotAuthenticated() {
        AuthException thrown = assertThrows(AuthException.class, () -> manager.getUserAdverts("inestistente@email.it"));
        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
    }

    @Test
    void removeAdvert_unknownAdvert_throwsAdvertNotAvailable() {
        for (String id : new String[] {null, "missing-id"}) {
            AdvException thrown = assertThrows(AdvException.class, () -> manager.removeAdvert(id, MAIL));
            assertEquals(List.of(AdvError.ADVERT_NOT_AVAILABLE), thrown.getErrors());
        }
    }

    @Test
    void removeAdvert_otherUserAdvert_throwsAdvertNotAvailableAndKeepsAdvert() {
        commitAdvert(storedAdvert("adv-1", "altroUtente", new Date(1000)));
        AdvException thrown = assertThrows(AdvException.class, () -> manager.removeAdvert("adv-1", MAIL));

        assertEquals(List.of(AdvError.ADVERT_NOT_AVAILABLE), thrown.getErrors());
        assertNotNull(adverts.searchAdvertById("adv-1"));
    }

    @Test
    void removeAdvert_unauthenticatedUser_throwsNotAuthenticatedAndKeepsAdvert() {
        commitAdvert(storedAdvert("adv-1", USERNAME, new Date(1000)));
        AuthException thrown = assertThrows(AuthException.class, () -> manager.removeAdvert("adv-1", null));

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
        assertNotNull(adverts.searchAdvertById("adv-1"));
    }

    @Test
    void removeAdvert_ownedAdvert_removesOnlyThatAdvert() throws Exception {
        commitAdvert(storedAdvert("toRemove", USERNAME, new Date(1000)));
        commitAdvert(storedAdvert("toKeep", USERNAME, new Date(2000)));

        manager.removeAdvert("toRemove", MAIL);

        Advert removed = adverts.advs().get("toRemove");

        assertNotNull(removed);
        assertEquals(AdvertStatus.REMOVED, removed.getStatus());

        assertNull(adverts.searchAdvertById("toRemove"));
        assertNotNull(adverts.searchAdvertById("toKeep"));

        assertEquals(List.of("toKeep"), manager.getUserAdverts(MAIL).stream().map(Advert::getId).toList());
    }

    @Test
    void modify_removedAdvert_throwsAdvertNotAvailable() throws Exception {
        commitAdvert(storedAdvert("adv-1", USERNAME, new Date(1000)));

        manager.removeAdvert("adv-1", MAIL);

        AdvException thrown = assertThrows(AdvException.class, () -> manager.modify("adv-1", MAIL, compliantAdvert()));

        assertEquals(List.of(AdvError.ADVERT_NOT_AVAILABLE), thrown.getErrors());
        assertEquals(AdvertStatus.REMOVED, adverts.advs().get("adv-1").getStatus());
    }

    @Test
    void removeAdvert_alreadyRemoved_throwsAdvertNotAvailable() throws Exception {
        commitAdvert(storedAdvert("adv-1", USERNAME, new Date(1000)));

        manager.removeAdvert("adv-1", MAIL);

        AdvException thrown = assertThrows(AdvException.class, () -> manager.removeAdvert("adv-1", MAIL));

        assertEquals(List.of(AdvError.ADVERT_NOT_AVAILABLE), thrown.getErrors());
        assertEquals(AdvertStatus.REMOVED, adverts.advs().get("adv-1").getStatus());
    }

    @Test
    void modify_validAdvert_preservesOriginalMetadata() throws Exception {
        Date publicationDate = new Date(1000);
        commitAdvert(storedAdvert("adv-1", USERNAME, publicationDate));

        Advert updated = compliantAdvert();
        updated.setTitle("  Nuovo   titolo ");
        updated.setId("fake-id");
        updated.setAuthor("fake-author");
        updated.setPublicationDate(new Date(9000));
        updated.setStatus(AdvertStatus.REMOVED);

        Advert result = manager.modify("adv-1", MAIL, updated);

        assertEquals("adv-1", result.getId());
        assertEquals(USERNAME, result.getAuthor());
        assertEquals(publicationDate, result.getPublicationDate());
        assertEquals("Nuovo titolo", result.getTitle());

        Advert stored = adverts.searchAdvertById("adv-1");
        assertEquals("Nuovo titolo", stored.getTitle());
        assertEquals(1, adverts.getAdvertsByAuthor(USERNAME).size());
        assertEquals(AdvertStatus.PUBLISHED, result.getStatus());
        assertEquals(AdvertStatus.PUBLISHED, stored.getStatus());
    }

    @Test
    void modify_invalidAdvert_doesNotModifyDatabase() {
        commitAdvert(storedAdvert("adv-1", USERNAME, new Date(1000)));

        Advert updated = compliantAdvert();
        updated.setTitle("   ");
        updated.setRequestedSkills(List.of(new Tag("Chitarra")));

        assertThrows(AdvException.class, () -> manager.modify("adv-1", MAIL, updated));

        assertEquals("Ripetizioni", adverts.searchAdvertById("adv-1").getTitle());

        assertTrue(catalogNames("Chit").isEmpty());
    }

    // Repository degli annunci che salva l'annuncio e poi fallisce
    private static class FailingAdvRepository extends AdvRepository {
        @Override
        public void saveAdvert(Advert adv) {
            super.saveAdvert(adv);
            throw new IllegalStateException("Errore simulato");
        }
    }

    private static class FailingExchangeRequestRepository extends ExchangeRequestRepository {

        @Override
        public void updateRequest(ExchangeRequest request) {
            super.updateRequest(request);
            throw new IllegalStateException("Errore simulato sulle richieste");
        }
    }

    @Test
    void publish_saveFailure_leavesTagCatalogUnchanged() {
        AdvManager failingManager = new AdvManager(new FailingAdvRepository(), users, catalog, exchangeRequests, new DatabaseTransactionRunner(), CLOCK);

        Advert advert = compliantAdvert();
        advert.setRequestedSkills(List.of(new Tag("Chitarra")));

        assertThrows(IllegalStateException.class, () -> failingManager.publish(advert, MAIL));

        assertTrue(catalogNames("Chit").isEmpty());
        assertTrue(adverts.getAdvertsByAuthor(USERNAME).isEmpty());
    }

    @Test
    void modify_saveFailure_leavesAdvertAndTagCatalogUnchanged() {
        commitAdvert(storedAdvert("adv-1", USERNAME, new Date(1000)));

        AdvManager failingManager = new AdvManager(new FailingAdvRepository(), users, catalog, exchangeRequests, new DatabaseTransactionRunner(), CLOCK);

        Advert updated = compliantAdvert();
        updated.setTitle("Titolo modificato");
        updated.setRequestedSkills(List.of(new Tag("Chitarra")));

        assertThrows(IllegalStateException.class, () -> failingManager.modify("adv-1", MAIL, updated));

        assertEquals("Ripetizioni", adverts.searchAdvertById("adv-1").getTitle());
        assertTrue(catalogNames("Chit").isEmpty());
    }

    @Test
    void getMyAdvert_ownedAdvert_returnsAdvert() throws Exception {
        commitAdvert(storedAdvert("adv-1", USERNAME, new Date(1000)));

        Advert result = manager.getMyAdvert("adv-1", MAIL);

        assertEquals("adv-1", result.getId());
        assertEquals(USERNAME, result.getAuthor());
        assertEquals("Ripetizioni", result.getTitle());
    }

    @Test
    void getMyAdvert_unknownAdvert_throwsAdvException() {
        AdvException thrown = assertThrows(AdvException.class, () -> manager.getMyAdvert("missing-id", MAIL));

        assertEquals(List.of(AdvError.ADVERT_NOT_AVAILABLE), thrown.getErrors());
    }

    @Test
    void getMyAdvert_otherUserAdvert_throwsAdvException() {
        commitAdvert(storedAdvert("adv-1", "altroUtente", new Date(1000)));

        AdvException thrown = assertThrows(AdvException.class, () -> manager.getMyAdvert("adv-1", MAIL));

        assertEquals(List.of(AdvError.ADVERT_NOT_AVAILABLE), thrown.getErrors());
    }

    @Test
    void getMyAdvert_unauthenticatedUser_throwsAuthException() {
        AuthException thrown = assertThrows(AuthException.class, () -> manager.getMyAdvert("adv-1", null));

        assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
    }

    @Test
    void modify_nullAdvert_throwsAdvExceptionAndDoesNotModifyDatabase() {

        commitAdvert(storedAdvert("adv-1", USERNAME, new Date(1000)));

        AdvException thrown = assertThrows(AdvException.class, () -> manager.modify("adv-1", MAIL, null));

        assertEquals(List.of(AdvError.INVALID_ADVERT), thrown.getErrors());

        assertEquals("Ripetizioni", adverts.searchAdvertById("adv-1").getTitle());
    }

    @Test
    void modify_removedTimeSlot_invalidatesPendingRequest() throws Exception {
        // Annuncio originale: lunedì 15:00–18:00
        TimeSlot removedSlot = new TimeSlot(Weekday.MONDAY, 15 * 60, 18 * 60);
        commitAdvert(storedAdvert("adv-1", USERNAME, new Date(1000)));

        // Richiesta in attesa associata alla fascia originale
        ExchangeRequest request = new ExchangeRequest();
        request.setId("request-1");
        request.setAdvertId("adv-1");
        request.setStudentUsername(STUDENT);
        request.setTimeSlot(removedSlot);
        request.record(new ExchangeRequestUpdate(SENT_AT, UpdateReason.SENT));

        exchangeRequests.saveRequest(request);
        DatabaseCore.commit();

        // Modifichiamo l'annuncio cambiando la fascia oraria
        Advert updated = compliantAdvert();
        updated.setAvailability(List.of(new TimeSlot(Weekday.TUESDAY, 15 * 60, 18 * 60)));

        manager.modify("adv-1", MAIL, updated);

        // La richiesta associata alla vecchia fascia deve essere invalidata
        ExchangeRequest stored = exchangeRequests.findRequestById("request-1");

        assertEquals(ExchangeRequestStatus.INVALIDATED, stored.getStatus());
    }

    @Test
    void modify_removedTimeSlot_recordsSlotRemovedUpdateAtClockInstant() throws Exception {
        TimeSlot removedSlot = new TimeSlot(Weekday.MONDAY, 15 * 60, 18 * 60);
        commitAdvert(storedAdvert("adv-1", USERNAME, new Date(1000)));

        ExchangeRequest request = new ExchangeRequest();
        request.setId("request-1");
        request.setAdvertId("adv-1");
        request.setStudentUsername(STUDENT);
        request.setTimeSlot(removedSlot);
        request.record(new ExchangeRequestUpdate(SENT_AT, UpdateReason.SENT));
        exchangeRequests.saveRequest(request);
        DatabaseCore.commit();

        Advert updated = compliantAdvert();
        updated.setAvailability(List.of(new TimeSlot(Weekday.TUESDAY, 15 * 60, 18 * 60)));

        manager.modify("adv-1", MAIL, updated);

        ExchangeRequest stored = exchangeRequests.findRequestById("request-1");
        assertEquals(List.of(UpdateReason.SENT, UpdateReason.SLOT_REMOVED), stored.getUpdates()
                .stream()
                .map(ExchangeRequestUpdate::getReason)
                .toList());
        ExchangeRequestUpdate recorded = stored.getUpdates().get(1);
        assertEquals(NOW_DATE, recorded.getAt());
        assertEquals(UpdateAuthor.SYSTEM, recorded.getAuthor());
        assertEquals(ExchangeRequestStatus.INVALIDATED, recorded.getStatus());
        assertEquals(SENT_AT, stored.getSentAt());
        assertEquals(NOW_DATE, stored.getUpdatedAt());
    }

    @Test
    void modify_removedTimeSlot_preservesAcceptedRequest() throws Exception {
        TimeSlot removedSlot = new TimeSlot(Weekday.MONDAY, 15 * 60, 18 * 60);

        commitAdvert(storedAdvert("adv-1", USERNAME, new Date(1000)));

        ExchangeRequest request = new ExchangeRequest();
        request.setId("request-1");
        request.setAdvertId("adv-1");
        request.setStudentUsername(STUDENT);
        request.setTimeSlot(removedSlot);
        request.setLessonDate("2026-12-07");
        request.record(new ExchangeRequestUpdate(SENT_AT, UpdateReason.ACCEPTED));

        exchangeRequests.saveRequest(request);
        DatabaseCore.commit();

        // Eliminiamo la fascia originale dall'annuncio
        Advert updated = compliantAdvert();
        updated.setAvailability(List.of(new TimeSlot(Weekday.TUESDAY, 15 * 60, 18 * 60)));

        manager.modify("adv-1", MAIL, updated);

        ExchangeRequest stored = exchangeRequests.findRequestById("request-1");

        assertEquals(ExchangeRequestStatus.ACCEPTED, stored.getStatus());
        assertEquals(1, stored.getUpdates().size());
        assertEquals("2026-12-07", stored.getLessonDate());
        assertEquals(removedSlot, stored.getTimeSlot());
    }

    @Test
    void modify_unchangedTimeSlot_preservesPendingRequest() throws Exception {
        TimeSlot removedSlot = new TimeSlot(Weekday.MONDAY, 15 * 60, 18 * 60);
        TimeSlot unchangedSlot = new TimeSlot(Weekday.TUESDAY, 10 * 60, 12 * 60);

        Advert original = storedAdvert("adv-1", USERNAME, new Date(1000));
        original.setAvailability(List.of(removedSlot, unchangedSlot));
        commitAdvert(original);

        // Richiesta associata alla fascia che rimarrà invariata
        ExchangeRequest request = new ExchangeRequest();
        request.setId("request-1");
        request.setAdvertId("adv-1");
        request.setStudentUsername(STUDENT);
        request.setTimeSlot(unchangedSlot);
        request.record(new ExchangeRequestUpdate(SENT_AT, UpdateReason.SENT));

        exchangeRequests.saveRequest(request);
        DatabaseCore.commit();

        // Rimuoviamo lunedì, mantenendo martedì
        Advert updated = compliantAdvert();
        updated.setAvailability(List.of(new TimeSlot(Weekday.TUESDAY, 10 * 60, 12 * 60)));

        manager.modify("adv-1", MAIL, updated);

        ExchangeRequest stored = exchangeRequests.findRequestById("request-1");

        assertEquals(ExchangeRequestStatus.WAITING, stored.getStatus());
        assertEquals(1, stored.getUpdates().size());
    }

    @Test
    void modify_removedTimeSlot_doesNotAffectOtherAdverts() throws Exception {
        TimeSlot slot = new TimeSlot(Weekday.MONDAY, 15 * 60, 18 * 60);

        // Due annunci con la stessa fascia
        commitAdvert(storedAdvert("adv-1", USERNAME, new Date(1000)));
        commitAdvert(storedAdvert("adv-2", USERNAME, new Date(2000)));

        // Richiesta in attesa associata al secondo annuncio
        ExchangeRequest request = new ExchangeRequest();
        request.setId("request-1");
        request.setAdvertId("adv-2");
        request.setStudentUsername(STUDENT);
        request.setTimeSlot(slot);
        request.record(new ExchangeRequestUpdate(SENT_AT, UpdateReason.SENT));

        exchangeRequests.saveRequest(request);
        DatabaseCore.commit();

        // Cambiamo la fascia soltanto del primo annuncio
        Advert updated = compliantAdvert();
        updated.setAvailability(List.of(new TimeSlot(Weekday.TUESDAY, 15 * 60, 18 * 60)));

        manager.modify("adv-1", MAIL, updated);

        ExchangeRequest stored = exchangeRequests.findRequestById("request-1");

        assertEquals(ExchangeRequestStatus.WAITING, stored.getStatus());
        assertEquals(1, stored.getUpdates().size());
    }

    @Test
    void modify_onlyTitleChanged_preservesPendingRequest() throws Exception {
        TimeSlot slot = new TimeSlot(Weekday.MONDAY, 15 * 60, 18 * 60);

        commitAdvert(storedAdvert("adv-1", USERNAME, new Date(1000)));

        ExchangeRequest request = new ExchangeRequest();
        request.setId("request-1");
        request.setAdvertId("adv-1");
        request.setStudentUsername(STUDENT);
        request.setTimeSlot(slot);
        request.record(new ExchangeRequestUpdate(SENT_AT, UpdateReason.SENT));

        exchangeRequests.saveRequest(request);
        DatabaseCore.commit();

        // Modifichiamo soltanto il titolo
        Advert updated = compliantAdvert();
        updated.setTitle("Nuovo titolo");

        manager.modify("adv-1", MAIL, updated);

        ExchangeRequest stored = exchangeRequests.findRequestById("request-1");

        assertEquals(ExchangeRequestStatus.WAITING, stored.getStatus());
        assertEquals("Nuovo titolo", adverts.searchAdvertById("adv-1").getTitle());
    }

    @Test
    void modify_changedTimeSlot_invalidatesPendingRequest() throws Exception {
        TimeSlot originalSlot = new TimeSlot(Weekday.MONDAY, 15 * 60, 18 * 60);

        commitAdvert(storedAdvert("adv-1", USERNAME, new Date(1000)));

        ExchangeRequest request = new ExchangeRequest();
        request.setId("request-1");
        request.setAdvertId("adv-1");
        request.setStudentUsername(STUDENT);
        request.setTimeSlot(originalSlot);
        request.record(new ExchangeRequestUpdate(SENT_AT, UpdateReason.SENT));

        exchangeRequests.saveRequest(request);
        DatabaseCore.commit();

        // Stesso giorno, ma orario modificato da 15–18 a 16–18
        Advert updated = compliantAdvert();
        updated.setAvailability(List.of(new TimeSlot(Weekday.MONDAY, 16 * 60, 18 * 60)));

        manager.modify("adv-1", MAIL, updated);

        ExchangeRequest stored = exchangeRequests.findRequestById("request-1");
        assertEquals(ExchangeRequestStatus.INVALIDATED, stored.getStatus());
        assertEquals(UpdateReason.SLOT_REMOVED, stored.getUpdates().get(1).getReason());
        assertEquals(NOW_DATE, stored.getUpdatedAt());
    }

    @Test
    void modify_requestUpdateFailure_rollsBackAdvertAndRequest() {
        TimeSlot originalSlot = new TimeSlot(Weekday.MONDAY, 15 * 60, 18 * 60);

        // Salviamo l'annuncio originale
        commitAdvert(storedAdvert("adv-1", USERNAME, new Date(1000)));

        // Creiamo una richiesta in attesa
        ExchangeRequest request = new ExchangeRequest();
        request.setId("request-1");
        request.setAdvertId("adv-1");
        request.setStudentUsername(STUDENT);
        request.setTimeSlot(originalSlot);
        request.record(new ExchangeRequestUpdate(SENT_AT, UpdateReason.SENT));

        exchangeRequests.saveRequest(request);
        DatabaseCore.commit();

        // Repository che aggiorna la richiesta e poi genera un errore
        AdvManager failingManager = new AdvManager(adverts, users, catalog, new FailingExchangeRequestRepository(), new DatabaseTransactionRunner(), CLOCK);

        // Modifichiamo la fascia dell'annuncio
        Advert updated = compliantAdvert();
        updated.setAvailability(List.of(new TimeSlot(Weekday.TUESDAY, 15 * 60, 18 * 60)));

        // L'operazione deve fallire
        assertThrows(IllegalStateException.class, () -> failingManager.modify("adv-1", MAIL, updated));

        // La modifica dell'annuncio deve essere annullata
        Advert stored = adverts.searchAdvertById("adv-1");
        assertEquals(List.of(originalSlot), stored.getAvailability());

        // Anche la richiesta deve tornare in stato WAITING
        ExchangeRequest storedRequest = exchangeRequests.findRequestById("request-1");

        assertEquals(ExchangeRequestStatus.WAITING, storedRequest.getStatus());
        assertEquals(1, storedRequest.getUpdates().size());
    }

    private static final TimeSlot MONDAY_SLOT = new TimeSlot(Weekday.MONDAY, 15 * 60, 18 * 60);
    private static final TimeSlot TUESDAY_SLOT = new TimeSlot(Weekday.TUESDAY, 15 * 60, 18 * 60);

    private static List<Tag> tags(String... names) {
        return Arrays.stream(names).map(Tag::new).toList();
    }
    private static List<String> names(List<Tag> tags) {
        return tags.stream().map(Tag::getName).toList();
    }
    private static UpdateReason reasonFor(ExchangeRequestStatus status) {
        return Arrays.stream(UpdateReason.values())
                .filter(reason -> reason.getStatus() == status)
                .findFirst()
                .orElseThrow();
    }
    private void commitAdvertTeaching(String id) {
        Advert advert = storedAdvert(id, USERNAME, new Date(1000));
        advert.setTaughtSkills(tags("Matematica", "Fisica"));
        commitAdvert(advert);
    }
    private void commitRequest(String advertId, ExchangeRequestStatus status) {
        ExchangeRequest request = new ExchangeRequest();
        request.setId("request-1");
        request.setAdvertId(advertId);
        request.setStudentUsername(STUDENT);
        request.setTimeSlot(MONDAY_SLOT);
        request.setInterestedSkills(tags("Matematica", "Fisica"));
        request.setOfferedSkills(tags("Cucina"));
        request.record(new ExchangeRequestUpdate(SENT_AT, reasonFor(status)));
        exchangeRequests.saveRequest(request);
        DatabaseCore.commit();
    }
    private static Advert unchangedSkillsAdvert() {
        Advert advert = compliantAdvert();
        advert.setTaughtSkills(tags("Matematica", "Fisica"));
        return advert;
    }
    private void assertRequestUnchanged(ExchangeRequestStatus status) {
        ExchangeRequest stored = exchangeRequests.findRequestById("request-1");
        assertEquals(status, stored.getStatus());
        assertEquals(1, stored.getUpdates().size());
        assertEquals(List.of("Cucina"), names(stored.getOfferedSkills()));
    }

    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"WAITING", "INVALIDATED"})
    void modify_noTagInCommonWithRequestedSkills_cancelsRequestAtClockInstant(ExchangeRequestStatus status) throws Exception {
        commitAdvertTeaching("adv-1");
        commitRequest("adv-1", status);
        Advert updated = unchangedSkillsAdvert();
        updated.setRequestedSkills(tags("Chitarra"));

        manager.modify("adv-1", MAIL, updated);

        ExchangeRequest stored = exchangeRequests.findRequestById("request-1");
        assertEquals(ExchangeRequestStatus.CANCELLED, stored.getStatus());
        assertEquals(2, stored.getUpdates().size());

        ExchangeRequestUpdate recorded = stored.getUpdates().get(1);
        assertEquals(UpdateReason.NO_COMMON_SKILLS, recorded.getReason());
        assertEquals(UpdateAuthor.SYSTEM, recorded.getAuthor());

        assertEquals(NOW_DATE, recorded.getAt());
        assertEquals(NOW_DATE, stored.getUpdatedAt());

        assertEquals(List.of("Cucina"), names(stored.getOfferedSkills()));
    }
    @Test
    void modify_interestSkillRemoved_invalidatesWaitingRequestAtClockInstant() throws Exception {
        commitAdvertTeaching("adv-1");
        commitRequest("adv-1", ExchangeRequestStatus.WAITING);
        Advert updated = unchangedSkillsAdvert();
        updated.setTaughtSkills(tags("Matematica"));

        manager.modify("adv-1", MAIL, updated);

        ExchangeRequest stored = exchangeRequests.findRequestById("request-1");
        assertEquals(ExchangeRequestStatus.INVALIDATED, stored.getStatus());
        assertEquals(2, stored.getUpdates().size());
        ExchangeRequestUpdate recorded = stored.getUpdates().get(1);
        assertEquals(UpdateReason.INTEREST_SKILL_REMOVED, recorded.getReason());
        assertEquals(UpdateAuthor.SYSTEM, recorded.getAuthor());

        assertEquals(NOW_DATE, recorded.getAt()); // L'aggiornamento è registrato all'istante del clock

        assertEquals(List.of("Cucina"), names(stored.getOfferedSkills()));
    }
    @Test
    void modify_noTagInCommonAndSlotRemoved_recordsOnlyNoCommonSkills() throws Exception {
        commitAdvertTeaching("adv-1");
        commitRequest("adv-1", ExchangeRequestStatus.WAITING);
        Advert updated = unchangedSkillsAdvert();
        updated.setRequestedSkills(tags("Chitarra"));
        updated.setAvailability(List.of(TUESDAY_SLOT));

        manager.modify("adv-1", MAIL, updated);

        ExchangeRequest stored = exchangeRequests.findRequestById("request-1");
        assertEquals(ExchangeRequestStatus.CANCELLED, stored.getStatus());
        assertEquals(List.of(UpdateReason.SENT, UpdateReason.NO_COMMON_SKILLS), stored.getUpdates()
                .stream()
                .map(ExchangeRequestUpdate::getReason)
                .toList());
    }
    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"ACCEPTED", "REJECTED", "RETREATED", "CANCELLED"})
    void modify_requestNotWaitingNorInvalidated_leavesRequestUnchanged(ExchangeRequestStatus status) throws Exception {
        commitAdvertTeaching("adv-1");
        commitRequest("adv-1", status);
        Advert updated = unchangedSkillsAdvert();
        updated.setRequestedSkills(tags("Chitarra"));
        updated.setTaughtSkills(tags("Matematica"));
        updated.setAvailability(List.of(TUESDAY_SLOT));

        manager.modify("adv-1", MAIL, updated);

        assertRequestUnchanged(status);
    }

    private static final String OPEN_LESSON = "2026-12-07";
    private static final String TUESDAY_LESSON = "2026-12-08";
    private static final String ENDED_LESSON = "2026-11-30";

    private void commitRequestOf(String id, String advertId, String student, ExchangeRequestStatus status, TimeSlot slot, String lessonDate) {
        ExchangeRequest request = new ExchangeRequest();
        request.setId(id);
        request.setAdvertId(advertId);
        request.setStudentUsername(student);
        request.setTimeSlot(slot);
        request.setLessonDate(lessonDate);
        request.setInterestedSkills(tags("Matematica", "Fisica"));
        request.setOfferedSkills(tags("Cucina"));
        request.record(new ExchangeRequestUpdate(SENT_AT, reasonFor(status)));
        exchangeRequests.saveRequest(request);
        DatabaseCore.commit();
    }
    private void assertRequestHasOnlyFirstUpdate(String id, ExchangeRequestStatus status) {
        ExchangeRequest stored = exchangeRequests.findRequestById(id);
        assertEquals(status, stored.getStatus());
        assertEquals(1, stored.getUpdates().size());
    }

    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"WAITING", "INVALIDATED"})
    void removeAdvert_waitingOrInvalidatedRequest_rejectsItAtClockInstant(ExchangeRequestStatus status) throws Exception {
        commitAdvertTeaching("adv-1");
        commitRequestOf("request-1", "adv-1", STUDENT, status, MONDAY_SLOT, OPEN_LESSON);

        manager.removeAdvert("adv-1", MAIL);

        ExchangeRequest stored = exchangeRequests.findRequestById("request-1");
        assertEquals(ExchangeRequestStatus.REJECTED, stored.getStatus());
        assertEquals(2, stored.getUpdates().size());
        ExchangeRequestUpdate recorded = stored.getUpdates().get(1);
        assertEquals(UpdateReason.ADVERT_REMOVED, recorded.getReason());
        assertEquals(UpdateAuthor.SYSTEM, recorded.getAuthor());
        assertEquals(NOW_DATE, recorded.getAt());
        assertEquals(AdvertStatus.REMOVED, adverts.searchAnyAdvertById("adv-1").getStatus());
    }
    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"REJECTED", "RETREATED", "CANCELLED"})
    void removeAdvert_requestInOtherStatuses_leavesRequestUnchanged(ExchangeRequestStatus status) throws Exception {
        commitAdvertTeaching("adv-1");
        commitRequestOf("request-1", "adv-1", STUDENT, status, MONDAY_SLOT, OPEN_LESSON);

        manager.removeAdvert("adv-1", MAIL);

        assertRequestHasOnlyFirstUpdate("request-1", status);
    }
    @Test
    void removeAdvert_acceptedRequestWithEndedLesson_removesAdvertAndKeepsRequest() throws Exception {
        commitAdvertTeaching("adv-1");
        commitRequestOf("request-1", "adv-1", STUDENT, ExchangeRequestStatus.ACCEPTED, MONDAY_SLOT, ENDED_LESSON);

        manager.removeAdvert("adv-1", MAIL);

        assertEquals(AdvertStatus.REMOVED, adverts.searchAnyAdvertById("adv-1").getStatus());
        assertRequestHasOnlyFirstUpdate("request-1", ExchangeRequestStatus.ACCEPTED);
    }
    @Test
    void removeAdvert_acceptedRequestWithLessonNotEnded_throwsExchangeInProgressAndChangesNothing() {
        commitAdvertTeaching("adv-1");
        commitRequestOf("request-1", "adv-1", STUDENT, ExchangeRequestStatus.ACCEPTED, MONDAY_SLOT, OPEN_LESSON);
        commitRequestOf("request-2", "adv-1", STUDENT, ExchangeRequestStatus.WAITING, TUESDAY_SLOT, TUESDAY_LESSON);

        AdvException thrown = assertThrows(AdvException.class, () -> manager.removeAdvert("adv-1", MAIL));

        assertEquals(List.of(AdvError.EXCHANGE_IN_PROGRESS), thrown.getErrors());
        assertEquals(AdvertStatus.PUBLISHED, adverts.searchAdvertById("adv-1").getStatus());
        assertRequestHasOnlyFirstUpdate("request-1", ExchangeRequestStatus.ACCEPTED);
        assertRequestHasOnlyFirstUpdate("request-2", ExchangeRequestStatus.WAITING);
    }
    @Test
    void removeAdvert_requestsOfOtherAdverts_leavesThemUnchanged() throws Exception {
        commitAdvertTeaching("adv-1");
        commitAdvertTeaching("adv-2");
        commitRequestOf("request-1", "adv-2", STUDENT, ExchangeRequestStatus.WAITING, MONDAY_SLOT, OPEN_LESSON);
        commitRequestOf("request-2", "adv-2", STUDENT, ExchangeRequestStatus.ACCEPTED, TUESDAY_SLOT, TUESDAY_LESSON);

        manager.removeAdvert("adv-1", MAIL);

        assertRequestHasOnlyFirstUpdate("request-1", ExchangeRequestStatus.WAITING);
        assertRequestHasOnlyFirstUpdate("request-2", ExchangeRequestStatus.ACCEPTED);
    }
    @Test
    void removeAdvert_requestUpdateFailure_keepsAdvertAndRequest() {
        commitAdvertTeaching("adv-1");
        commitRequestOf("request-1", "adv-1", STUDENT, ExchangeRequestStatus.WAITING, MONDAY_SLOT, OPEN_LESSON);
        AdvManager failingManager = new AdvManager(adverts, users, catalog, new FailingExchangeRequestRepository(), new DatabaseTransactionRunner(), CLOCK);

        assertThrows(IllegalStateException.class, () -> failingManager.removeAdvert("adv-1", MAIL));

        assertEquals(AdvertStatus.PUBLISHED, adverts.searchAdvertById("adv-1").getStatus());
        assertRequestHasOnlyFirstUpdate("request-1", ExchangeRequestStatus.WAITING);
    }
    @Test
    void previewModify_interestSkillRemoved_countsWaitingAsInvalidatedAndAcceptedAsAccepted() throws Exception {
        commitAdvertTeaching("adv-1");
        commitRequestOf("waiting", "adv-1", STUDENT, ExchangeRequestStatus.WAITING, MONDAY_SLOT, OPEN_LESSON);
        commitRequestOf("accepted", "adv-1", STUDENT, ExchangeRequestStatus.ACCEPTED, MONDAY_SLOT, OPEN_LESSON);
        Advert updated = unchangedSkillsAdvert();
        updated.setTaughtSkills(tags("Matematica"));

        AdvertUpdateEffects effects = manager.previewModify("adv-1", MAIL, updated);

        assertEquals(1, effects.getInvalidated());
        assertEquals(0, effects.getCancelled());
        assertEquals(1, effects.getAccepted());
    }
    @Test
    void previewModify_modificationWithoutEffectOnRequests_returnsEmptyEffects() throws Exception {
        commitAdvertTeaching("adv-1");
        commitRequestOf("waiting", "adv-1", STUDENT, ExchangeRequestStatus.WAITING, MONDAY_SLOT, OPEN_LESSON);
        commitRequestOf("accepted", "adv-1", STUDENT, ExchangeRequestStatus.ACCEPTED, MONDAY_SLOT, OPEN_LESSON);
        Advert updated = unchangedSkillsAdvert();
        updated.setTitle("Nuovo titolo");

        assertTrue(manager.previewModify("adv-1", MAIL, updated).isEmpty());
    }
    @Test
    void previewModify_unknownAdvertOrAdvertOfAnotherUser_throwsAdvertNotAvailable() {
        commitAdvert(storedAdvert("adv-2", "hamilton", new Date(1000)));

        for (String id : new String[] {"missing-id", "adv-2", null}) {
            AdvException thrown = assertThrows(AdvException.class, () -> manager.previewModify(id, MAIL, compliantAdvert()));
            assertEquals(List.of(AdvError.ADVERT_NOT_AVAILABLE), thrown.getErrors());
        }
    }
    @Test
    void previewModify_invalidAdvert_throwsAdvExceptionAndSavesNothing() {
        commitAdvert(storedAdvert("adv-1", USERNAME, new Date(1000)));
        Advert updated = compliantAdvert();
        updated.setTitle("   ");

        AdvException thrown = assertThrows(AdvException.class, () -> manager.previewModify("adv-1", MAIL, updated));

        assertEquals(List.of(AdvError.TITLE_MISSING), thrown.getErrors());
        assertEquals("Ripetizioni", adverts.searchAdvertById("adv-1").getTitle());
    }
    @Test
    void previewModify_unauthenticatedUser_throwsNotAuthenticated() {
        commitAdvert(storedAdvert("adv-1", USERNAME, new Date(1000)));

        for (String email : new String[] {null, "inesistente@email.it"}) {
            AuthException thrown = assertThrows(AuthException.class, () -> manager.previewModify("adv-1", email, compliantAdvert()));
            assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
        }
    }

    @Test
    void getOtherUsersAdverts_ownAndOtherAdverts_returnsOnlyOtherAdverts() throws Exception {
        commitAdvert(storedAdvert("adv-1", USERNAME, new Date(1000)));
        commitAdvert(storedAdvert("adv-2", USERNAME, new Date(1000)));
        commitAdvert(storedAdvert("adv-3", USERNAME, new Date(1000)));
        commitAdvert(storedAdvert("adv-4", USERNAME, new Date(1000)));

        commitAdvert(storedAdvert("adv-5", "hamilton", new Date(1000)));
        commitAdvert(storedAdvert("adv-6", "verstappen", new Date(1000)));
        commitAdvert(storedAdvert("adv-7", "leclerc", new Date(1000)));
        commitAdvert(storedAdvert("adv-8", "vettel", new Date(1000)));

        List<Advert> retrieved = manager.getOtherUsersAdverts(MAIL);

        assertEquals(List.of("adv-5", "adv-6", "adv-7", "adv-8"), retrieved.stream()
                .map(Advert::getId)
                .sorted()
                .toList());
    }

    @Test
    void getOtherUsersAdverts_unauthenticatedUser_throwsNotAuthenticated() {
        for (String email : new String[] {null, "inesistente@email.it"}) {
            AuthException thrown = assertThrows(AuthException.class, () -> manager.getOtherUsersAdverts(email));
            assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
        }
    }

    @Test
    void getOtherUsersAdvert_advertOfAnotherUser_returnsAdvert() throws Exception {
        commitAdvert(storedAdvert("adv-1", "hamilton", new Date(1000)));
        Advert result = manager.getOtherUsersAdvert("adv-1", MAIL);

        assertEquals("adv-1", result.getId());
        assertEquals("hamilton", result.getAuthor());
        assertEquals("Ripetizioni", result.getTitle());
    }

    @Test
    void getOtherUsersAdvert_ownAdvert_throwsAdvertNotAvailable() {
        commitAdvert(storedAdvert("adv-1", USERNAME, new Date(1000)));
        AdvException thrown = assertThrows(AdvException.class, () -> manager.getOtherUsersAdvert("adv-1", MAIL));

        assertEquals(List.of(AdvError.ADVERT_NOT_AVAILABLE), thrown.getErrors());
    }

    @Test
    void getOtherUsersAdvert_unknownAdvert_throwsAdvertNotAvailable() {
        AdvException thrown = assertThrows(AdvException.class, () -> manager.getOtherUsersAdvert("missing-id", MAIL));
        assertEquals(List.of(AdvError.ADVERT_NOT_AVAILABLE), thrown.getErrors());
    }
    @Test
    void getOtherUsersAdvert_unauthenticatedUser_throwsNotAuthenticated() {
        commitAdvert(storedAdvert("adv-1", "hamilton", new Date(1000)));
        for (String email : new String[] {null, "inesistente@email.it"}) {
            AuthException thrown = assertThrows(AuthException.class, () -> manager.getOtherUsersAdvert("adv-1", email));
            assertEquals(AuthError.NOT_AUTHENTICATED, thrown.getError());
        }
    }

    @Test
    void getAdvertsByAuthor_authorWithAdverts_returnsOnlyHisAdvertsFromMostRecent() {
        commitAdvert(storedAdvert("old", USERNAME, new Date(1000)));
        commitAdvert(storedAdvert("new", USERNAME, new Date(3000)));
        commitAdvert(storedAdvert("middle", USERNAME, new Date(2000)));
        commitAdvert(storedAdvert("other", "altroAutore", new Date(4000)));

        List<Advert> result = manager.retrieveAuthorsAdverts(USERNAME);

        assertEquals(List.of("new", "middle", "old"), result.stream().map(Advert::getId).toList());
    }

    @Test
    void getAdvertsByAuthor_authorWithoutAdverts_returnsEmptyList() {
        commitAdvert(storedAdvert("other", "altroAutore", new Date(1000)));

        List<Advert> result = manager.retrieveAuthorsAdverts(USERNAME);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getAdvertsByAuthor_nullUsername_returnsEmptyList() {
        commitAdvert(storedAdvert("adv-1", USERNAME, new Date(1000)));

        List<Advert> result = manager.retrieveAuthorsAdverts(null);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }
}
