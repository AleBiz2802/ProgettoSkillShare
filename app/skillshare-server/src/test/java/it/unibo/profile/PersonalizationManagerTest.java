package it.unibo.profile;

import it.unibo.database.DatabaseCore;
import it.unibo.database.DatabaseTransactionRunner;
import it.unibo.adv.AdvRepository;
import it.unibo.adv.Advert;
import it.unibo.exchange.ExchangeRequest;
import it.unibo.exchange.ExchangeRequestRepository;
import it.unibo.exchange.ExchangeRequestStatus;
import it.unibo.exchange.ExchangeRequestUpdate;
import it.unibo.exchange.UpdateAuthor;
import it.unibo.exchange.UpdateReason;
import it.unibo.skill.Tag;
import it.unibo.skill.TagError;
import it.unibo.skill.TagException;
import it.unibo.skill.TagRepository;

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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class PersonalizationManagerTest {
    private static final String EMAIL = "prova@email.it";
    private static final String STUDENT = "Mario";
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
    private static final Date NOW = new Date(CLOCK.millis());
    private static final Date SENT_AT = new Date(1000);

    private PersonalizationManager personalizationManager;
    private UserRepository userRepository;
    private TagRepository tagRepository;
    private AdvRepository advRepository;
    private ExchangeRequestRepository exchangeRequests;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();

        userRepository = mock(UserRepository.class);
        tagRepository = mock(TagRepository.class);
        advRepository = mock(AdvRepository.class);
        exchangeRequests = new ExchangeRequestRepository();

        personalizationManager = new PersonalizationManager(userRepository, tagRepository, advRepository, exchangeRequests, new DatabaseTransactionRunner(), CLOCK);
    }

    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    /**
     * Verifica che un utente inesistente provochi
     * un errore di autenticazione.
     */
    @Test
    void updateProfile_utenteNonEsistente_lanciaAuthException() throws AuthException {

        when(userRepository.requireProfile(EMAIL)).thenThrow(new AuthException(AuthError.NOT_AUTHENTICATED));

        AuthException exception = assertThrows(AuthException.class, () -> personalizationManager.updateProfile(EMAIL, "Bio valida", List.of()));

        assertEquals(AuthError.NOT_AUTHENTICATED, exception.getError());

        verify(userRepository).requireProfile(EMAIL);
        verifyNoInteractions(tagRepository);
    }

    /**
     * Verifica che una biografia lunga esattamente
     * 500 caratteri venga accettata.
     */
    @Test
    void updateProfile_bio500Caratteri_successo() throws Exception {
        User user = new User(EMAIL);
        String bio = "a".repeat(500);

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);

        when(userRepository.updateProfile(EMAIL, bio, List.of())).thenReturn(user);

        User result = personalizationManager.updateProfile(EMAIL, bio, List.of());

        assertSame(user, result);

        verify(userRepository).updateProfile(EMAIL, bio, List.of());
    }

    /**
     * Verifica che una biografia di 501 caratteri
     * venga rifiutata senza modificare il profilo.
     */
    @Test
    void updateProfile_bio501Caratteri_lanciaProfileException() {

        User user = new User(EMAIL);
        String bio = "a".repeat(501);

        when(userRepository.getProfile(EMAIL)).thenReturn(user);

        ProfileException exception = assertThrows(ProfileException.class, () -> personalizationManager.updateProfile(EMAIL, bio, List.of()));

        assertEquals(ProfileError.BIO_TOO_LONG, exception.getError());

        verify(userRepository, never()).updateProfile(anyString(), anyString(), anyList());

        verifyNoInteractions(tagRepository);
    }

    /**
     * Verifica che una biografia vuota venga accettata.
     */
    @Test
    void updateProfile_bioVuota_successo() throws Exception {
        User user = new User(EMAIL);

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);

        when(userRepository.updateProfile(EMAIL, "", List.of())).thenReturn(user);

        User result = personalizationManager.updateProfile(EMAIL, "", List.of());

        assertSame(user, result);

        verify(userRepository).updateProfile(EMAIL, "", List.of());
    }

    /**
     * Verifica che i nuovi tag vengano salvati
     * e sostituiscano quelli precedenti.
     */
    @Test
    void updateProfile_nuoviTag_successo() throws Exception {
        User user = new User(EMAIL);

        Tag javaInput = new Tag("Java");
        Tag pythonInput = new Tag("Python");

        Tag javaSaved = new Tag("Java");
        Tag pythonSaved = new Tag("Python");

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);

        when(tagRepository.findOrCreate("Java")).thenReturn(javaSaved);
        when(tagRepository.findOrCreate("Python")).thenReturn(pythonSaved);

        when(userRepository.updateProfile(EMAIL, "Bio", List.of(javaSaved, pythonSaved))).thenReturn(user);

        User result = personalizationManager.updateProfile(EMAIL, "Bio", List.of(javaInput, pythonInput));

        assertSame(user, result);

        verify(tagRepository).findOrCreate("Java");
        verify(tagRepository).findOrCreate("Python");

        verify(userRepository).updateProfile(EMAIL, "Bio", List.of(javaSaved, pythonSaved));
    }

    /**
     * Verifica che un tag non valido provochi
     * TagException senza creare tag e senza modificare il profilo.
     */
    @Test
    void updateProfile_tagNonValido_lanciaTagException() throws AuthException{

        User user = new User(EMAIL);

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);

        assertThrows(TagException.class, () -> personalizationManager.updateProfile(EMAIL, "Bio", List.of(new Tag("ab"))));

        verifyNoInteractions(tagRepository);

        verify(userRepository, never()).updateProfile(anyString(), anyString(), anyList());
    }

    /**
     * Verifica che due tag equivalenti vengano rifiutati
     * senza creare tag e senza modificare il profilo.
     */
    @Test
    void updateProfile_tagEquivalenti_lanciaProfileException() throws AuthException{

        User user = new User(EMAIL);

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);

        ProfileException exception = assertThrows(ProfileException.class, () -> personalizationManager.updateProfile(EMAIL, "Bio", List.of(new Tag("Java"), new Tag("JAVA"))));

        assertEquals(ProfileError.DUPLICATE_TAGS, exception.getError());

        verifyNoInteractions(tagRepository);

        verify(userRepository, never()).updateProfile(anyString(), anyString(), anyList());
    }

    @Test
    void updateProfile_repositoryFailure_insertsNoNewTagInCatalog() throws Exception {
        TagRepository catalog = new TagRepository();
        PersonalizationManager manager = new PersonalizationManager(userRepository, catalog, advRepository, exchangeRequests, new DatabaseTransactionRunner(), CLOCK);

        when(userRepository.requireProfile(EMAIL)).thenReturn(new User(EMAIL));
        when(userRepository.updateProfile(eq(EMAIL), anyString(), anyList())).thenThrow(new IllegalStateException("Errore simulato"));

        assertThrows(IllegalStateException.class, () -> manager.updateProfile(EMAIL, "Bio", List.of(new Tag("Chitarra"))));

        assertTrue(catalog.suggest("Chit", List.of()).isEmpty());
    }

    @Test
    void setPhoto_unknownUser_throwsAuthException() throws Exception {
        when(userRepository.requireProfile(EMAIL)).thenThrow(new AuthException(AuthError.NOT_AUTHENTICATED));

        AuthException exception = assertThrows(AuthException.class,
                () -> personalizationManager.setPhoto(EMAIL, "foto.jpg"));

        assertEquals(AuthError.NOT_AUTHENTICATED, exception.getError());
        verify(userRepository, never()).setPhoto(anyString(), anyString());
    }

    @Test
    void removePhoto_unknownUser_throwsAuthException() throws Exception {
        when(userRepository.requireProfile(EMAIL)).thenThrow(new AuthException(AuthError.NOT_AUTHENTICATED));

        AuthException exception = assertThrows(AuthException.class,
                () -> personalizationManager.removePhoto(EMAIL));

        assertEquals(AuthError.NOT_AUTHENTICATED, exception.getError());
        verify(userRepository, never()).removePhoto(anyString());
    }

    @Test
    void getAdvertsUsingTag_tagUsed_returnsAdvertIds() {

        Tag tag = new Tag("Java");

        Advert adv1 = new Advert();
        adv1.setTitle("adv-1");

        Advert adv2 = new Advert();
        adv2.setTitle("adv-2");

        when(advRepository.getAdvertsUsingTag(tag, "Mario")).thenReturn(List.of(adv1, adv2));

        List<String> result = personalizationManager.getAdvertsUsingTag(tag, "Mario");

        verify(advRepository).getAdvertsUsingTag(tag, "Mario");

        assertEquals(List.of("adv-1", "adv-2"), result);
    }

    @Test
    void getAdvertsUsingTag_tagNotUsed_returnsEmptyList(){

        Tag tag = new Tag("Python");

        when(advRepository.getAdvertsUsingTag(tag, "Mario")).thenReturn(List.of());

        List<String> result = personalizationManager.getAdvertsUsingTag(tag, "Mario");

        assertTrue(result.isEmpty());

        verify(advRepository).getAdvertsUsingTag(tag, "Mario");
    }

    @Test
    void updateProfile_removeUnusedTag_success() throws Exception {
        User user = new User(EMAIL);
        user.setUsername("Mario");
        user.replaceTag(List.of(new Tag("Java"), new Tag("Python")));

        Tag javaSaved = new Tag("Java");

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);
        when(advRepository.getAdvertsUsingTag(any(Tag.class), eq("Mario"))).thenReturn(List.of());
        when(tagRepository.findOrCreate("Java")).thenReturn(javaSaved);
        when(userRepository.updateProfile(EMAIL, "Bio", List.of(javaSaved))).thenReturn(user);

        when(userRepository.updateProfile(eq(EMAIL), eq("Bio aggiornata"), anyList())).thenReturn(user);

		User result = personalizationManager.updateProfile(EMAIL, "Bio aggiornata", List.of(new Tag("Java")));

        assertSame(user, result);

        verify(userRepository).updateProfile(EMAIL, "Bio aggiornata", List.of(javaSaved));

        verify(advRepository).getAdvertsUsingTag(any(Tag.class), eq("Mario"));
    }

    @Test
    void updateProfile_removeUsedTag_throwsTagException() throws Exception {
        User user = new User(EMAIL);
        user.setUsername("Mario");
        user.replaceTag(List.of(new Tag("Java"), new Tag("Python")));

        when(userRepository.getProfile(EMAIL)).thenReturn(user);

        Advert advert = new Advert();
        advert.setTitle("adv-1");

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);
        when(advRepository.getAdvertsUsingTag(any(Tag.class), eq("Mario"))).thenReturn(List.of(advert));

        TagException exception = assertThrows(TagException.class, () -> personalizationManager.updateProfile(EMAIL, "Bio aggiornata", List.of(new Tag("Java"))));

        assertEquals(TagError.USED_IN_ANNOUNCEMENT, exception.getError());
        verify(userRepository, never()).updateProfile(anyString(), anyString(), anyList());
        verifyNoInteractions(tagRepository);
    }

    @Test
    void updateProfile_nullTagsWithUsedTag_throwsTagException() throws AuthException{
        User user = new User(EMAIL);
        user.setUsername("Mario");
        user.replaceTag(List.of(new Tag("Java")));

        when(userRepository.getProfile(EMAIL)).thenReturn(user);

        Advert advert = new Advert();
        advert.setTitle("adv-1");

        when(userRepository.requireProfile(EMAIL)).thenReturn(user);
        when(advRepository.getAdvertsUsingTag(any(Tag.class), eq("Mario"))).thenReturn(List.of(advert));

        TagException exception = assertThrows(TagException.class, () -> personalizationManager.updateProfile(EMAIL, "Bio", null));

        assertEquals(TagError.USED_IN_ANNOUNCEMENT, exception.getError());

        verify(userRepository, never()).updateProfile(anyString(), anyString(), anyList());

        verifyNoInteractions(tagRepository);
    }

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
    private void registerStudent(String... tagNames) throws Exception {
        User user = new User(EMAIL);
        user.setUsername(STUDENT);
        user.replaceTag(tags(tagNames));
        when(userRepository.requireProfile(EMAIL)).thenReturn(user);
        when(userRepository.updateProfile(eq(EMAIL), anyString(), anyList())).thenReturn(user);
        when(tagRepository.findOrCreate(anyString())).thenAnswer(invocation -> new Tag(invocation.getArgument(0)));
    }
    private void publishAdvert(String id, String... requestedNames) {
        Advert advert = new Advert();
        advert.setId(id);
        advert.setRequestedSkills(tags(requestedNames));
        when(advRepository.searchAnyAdvertById(id)).thenReturn(advert);
    }
    private void storeRequest(String id, String advertId, String student, String teacher, ExchangeRequestStatus status, String... offeredNames) {
        ExchangeRequest request = new ExchangeRequest();
        request.setId(id);
        request.setAdvertId(advertId);
        request.setStudentUsername(student);
        request.setTeacherUsername(teacher);
        request.setOfferedSkills(tags(offeredNames));
        request.record(new ExchangeRequestUpdate(SENT_AT, reasonFor(status)));
        exchangeRequests.saveRequest(request);
        DatabaseCore.commit();
    }
    private void assertUnchanged(String requestId, ExchangeRequestStatus status, String... offeredNames) {
        ExchangeRequest stored = exchangeRequests.findRequestById(requestId);
        assertEquals(status, stored.getStatus());
        assertEquals(1, stored.getUpdates().size());
        assertEquals(List.of(offeredNames), names(stored.getOfferedSkills()));
    }
    private static class FailingExchangeRequestRepository extends ExchangeRequestRepository {
        @Override
        public void updateRequest(ExchangeRequest request) {
            super.updateRequest(request);
            throw new IllegalStateException("Errore simulato sulle richieste");
        }
    }
    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"WAITING", "INVALIDATED"})
    void updateProfile_lastCommonTagRemoved_cancelsRequestAtClockInstant(ExchangeRequestStatus status) throws Exception {
        registerStudent("Java", "Cucina");
        publishAdvert("adv-1", "Cucina");
        storeRequest("request-1", "adv-1", STUDENT, "Luca", status, "Cucina");

        personalizationManager.updateProfile(EMAIL, "Bio", tags("Java"));

        ExchangeRequest stored = exchangeRequests.findRequestById("request-1");
        assertEquals(ExchangeRequestStatus.CANCELLED, stored.getStatus());
        assertEquals(2, stored.getUpdates().size());
        ExchangeRequestUpdate recorded = stored.getUpdates().get(1);
        assertEquals(UpdateReason.NO_COMMON_SKILLS, recorded.getReason());
        assertEquals(UpdateAuthor.SYSTEM, recorded.getAuthor());
        assertEquals(NOW, recorded.getAt());
        assertEquals(NOW, stored.getUpdatedAt());
        assertEquals(List.of("Cucina"), names(stored.getOfferedSkills()));
    }
    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"WAITING", "INVALIDATED"})
    void updateProfile_commonTagRemains_recalculatesOfferedSkillsAndKeepsStatus(ExchangeRequestStatus status) throws Exception {
        registerStudent("Cucina", "Java");
        publishAdvert("adv-1", "Cucina", "Giardinaggio");
        storeRequest("request-1", "adv-1", STUDENT, "Luca", status, "Cucina");

        personalizationManager.updateProfile(EMAIL, "Bio", tags("Giardinaggio", "Java"));

        assertUnchanged("request-1", status, "Giardinaggio");
    }
    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"ACCEPTED", "REJECTED", "RETREATED", "CANCELLED"})
    void updateProfile_requestNotWaitingNorInvalidated_leavesRequestUnchanged(ExchangeRequestStatus status) throws Exception {
        registerStudent("Cucina");
        publishAdvert("adv-1", "Cucina");
        storeRequest("request-1", "adv-1", STUDENT, "Luca", status, "Cucina");

        personalizationManager.updateProfile(EMAIL, "Bio", tags("Java"));

        assertUnchanged("request-1", status, "Cucina");
    }
    @Test
    void updateProfile_userIsTeacherOfRequest_leavesRequestUnchanged() throws Exception {
        registerStudent("Cucina");
        publishAdvert("adv-1", "Cucina");
        storeRequest("request-1", "adv-1", "Luca", STUDENT, ExchangeRequestStatus.WAITING, "Cucina");

        personalizationManager.updateProfile(EMAIL, "Bio", tags("Java"));

        assertUnchanged("request-1", ExchangeRequestStatus.WAITING, "Cucina");
    }
    @Test
    void updateProfile_requestOfUnknownAdvert_leavesRequestUnchanged() throws Exception {
        registerStudent("Cucina");
        storeRequest("request-1", "adv-1", STUDENT, "Luca", ExchangeRequestStatus.WAITING, "Cucina");

        personalizationManager.updateProfile(EMAIL, "Bio", tags("Java"));

        assertUnchanged("request-1", ExchangeRequestStatus.WAITING, "Cucina");
    }
    @Test
    void updateProfile_requestUpdateFailure_leavesRequestUnchanged() throws Exception {
        registerStudent("Cucina");
        publishAdvert("adv-1", "Cucina");
        storeRequest("request-1", "adv-1", STUDENT, "Luca", ExchangeRequestStatus.WAITING, "Cucina");
        PersonalizationManager failingManager = new PersonalizationManager(userRepository, tagRepository, advRepository, new FailingExchangeRequestRepository(), new DatabaseTransactionRunner(), CLOCK);

        assertThrows(IllegalStateException.class, () -> failingManager.updateProfile(EMAIL, "Bio", tags("Java")));

        assertUnchanged("request-1", ExchangeRequestStatus.WAITING, "Cucina");
    }
}