package it.unibo.exchange;

import it.unibo.database.DatabaseTransactionRunner;
import it.unibo.database.DatabaseCore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ExchangeRequestRepositoryTest {

    private ExchangeRequestRepository repository;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        repository = new ExchangeRequestRepository();
    }

    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    /**
     * Crea una richiesta di prova associata a un annuncio.
     */
    private static ExchangeRequest request(String id, String advertId, ExchangeRequestStatus status) {

        ExchangeRequest request = new ExchangeRequest();
        request.setId(id);
        request.setAdvertId(advertId);
        request.changeStatus(status, null);

        return request;
    }
    private static Set<String> idsOf(List<ExchangeRequest> requests) {
        return Set.copyOf(requests.stream().map(ExchangeRequest::getId).toList());
    }

    @Test
    void saveRequest_validRequest_canBeRetrieved() {

        repository.saveRequest(request("request-1", "advert-1", ExchangeRequestStatus.WAITING));

        ExchangeRequest result = repository.findRequestById("request-1");

        assertNotNull(result);
        assertEquals("advert-1", result.getAdvertId());
        assertEquals(ExchangeRequestStatus.WAITING, result.getStatus());
    }

    @Test
    void saveRequest_duplicateId_throwsException() {

        repository.saveRequest(request("request-1", "advert-1", ExchangeRequestStatus.WAITING));

        assertThrows(IllegalArgumentException.class, () -> repository.saveRequest(request("request-1", "advert-2", ExchangeRequestStatus.WAITING)));

        assertEquals("advert-1", repository.findRequestById("request-1").getAdvertId());
    }

    @Test
    void findRequestById_unknownId_returnsNull() {

        assertNull(repository.findRequestById("unknown"));
        assertNull(repository.findRequestById(null));
    }

    @Test
    void updateRequest_changesStatus() {

        repository.saveRequest(request("request-1", "advert-1", ExchangeRequestStatus.WAITING));

        ExchangeRequest modified = request("request-1", "advert-1", ExchangeRequestStatus.INVALIDATED);

        repository.updateRequest(modified);

        assertEquals(ExchangeRequestStatus.INVALIDATED, repository.findRequestById("request-1").getStatus());
    }

    @Test
    void updateRequest_unknownId_throwsException() {

        assertThrows(IllegalArgumentException.class, () -> repository.updateRequest(request("unknown", "advert-1", ExchangeRequestStatus.WAITING)));

        assertNull(repository.findRequestById("unknown"));
    }

    @Test
    void findRequestsByAdvertId_returnsOnlyMatchingAdvert() {

        repository.saveRequest(request("request-1", "advert-1", ExchangeRequestStatus.WAITING));

        repository.saveRequest(request("request-2", "advert-1", ExchangeRequestStatus.INVALIDATED));

        repository.saveRequest(request("request-3", "advert-2", ExchangeRequestStatus.WAITING));

        List<ExchangeRequest> results = repository.findRequestsByAdvertId("advert-1");

        assertEquals(2, results.size());

        assertTrue(results.stream().allMatch(r -> "advert-1".equals(r.getAdvertId())));
    }

    @Test
    void findPendingRequestsByAdvertId_filtersByAdvertAndStatus() {

        repository.saveRequest(request("request-1", "advert-1", ExchangeRequestStatus.WAITING));

        repository.saveRequest(request("request-2", "advert-1", ExchangeRequestStatus.ACCEPTED));

        repository.saveRequest(request("request-3", "advert-2", ExchangeRequestStatus.WAITING));

        List<ExchangeRequest> results = repository.findPendingRequestsByAdvertId("advert-1");

        assertEquals(1, results.size());
        assertEquals("request-1", results.get(0).getId());
    }

    private static ExchangeRequest between(String id, String student, String teacher, ExchangeRequestStatus status) {
        ExchangeRequest request = request(id, "advert-1", status);
        request.setStudentUsername(student);
        request.setTeacherUsername(teacher);
        return request;
    }

    @Test
    void findAcceptedRequestsByUser_userInAnyRole_returnsOnlyAcceptedRequestsOfThatUser() {
        repository.saveRequest(between("request-1", "anna", "luca", ExchangeRequestStatus.ACCEPTED));
        repository.saveRequest(between("request-2", "luca", "anna", ExchangeRequestStatus.ACCEPTED));
        repository.saveRequest(between("request-3", "anna", "luca", ExchangeRequestStatus.WAITING));
        repository.saveRequest(between("request-4", "marco", "luca", ExchangeRequestStatus.ACCEPTED));

        List<ExchangeRequest> results = repository.findAcceptedRequestsByUser("anna");

        assertEquals(Set.of("request-1", "request-2"), Set.copyOf(results.stream()
                .map(ExchangeRequest::getId)
                .toList()));
    }
    @Test
    void findAcceptedRequestsByUser_nullUsername_returnsEmptyList() {
        repository.saveRequest(between("request-1", "anna", "luca", ExchangeRequestStatus.ACCEPTED));

        assertTrue(repository.findAcceptedRequestsByUser(null).isEmpty());
    }
    @Test
    void findRequestsBetween_teacherOrStudentAndStatus_returnsOnlyRequestsOfThePair() {
        repository.saveRequest(between("request-1", "anna", "luca", ExchangeRequestStatus.WAITING));
        repository.saveRequest(between("request-2", "luca", "anna", ExchangeRequestStatus.REJECTED));
        repository.saveRequest(between("request-3", "anna", "marco", ExchangeRequestStatus.WAITING));
        repository.saveRequest(between("request-4", "marco", "luca", ExchangeRequestStatus.WAITING));

        assertEquals(Set.of("request-1", "request-2"), idsOf(repository.findRequestsBetween("anna", "luca")));
        assertEquals(Set.of("request-1", "request-2"), idsOf(repository.findRequestsBetween("luca", "anna")));
    }
    @Test
    void findRequestsBetween_nullUsername_returnsEmptyList() {
        repository.saveRequest(between("request-1", "anna", "luca", ExchangeRequestStatus.WAITING));

        assertTrue(repository.findRequestsBetween(null, "luca").isEmpty());
        assertTrue(repository.findRequestsBetween("anna", null).isEmpty());
    }
    @Test
    void findRequestsByUser_userInAnyRoleAndStatus_returnsAllRequestsOfThatUser() {
        repository.saveRequest(between("request-1", "anna", "luca", ExchangeRequestStatus.WAITING));
        repository.saveRequest(between("request-2", "marco", "anna", ExchangeRequestStatus.REJECTED));
        repository.saveRequest(between("request-3", "marco", "luca", ExchangeRequestStatus.ACCEPTED));

        assertEquals(Set.of("request-1", "request-2"), idsOf(repository.findRequestsByUser("anna")));
    }
    @Test
    void findRequestsByUser_nullUsername_returnsEmptyList() {
        repository.saveRequest(between("request-1", "anna", "luca", ExchangeRequestStatus.WAITING));

        assertTrue(repository.findRequestsByUser(null).isEmpty());
    }

    @Test
    void updateRequest_rollbackRestoresOriginalStatus() {

        repository.saveRequest(request("request-1", "advert-1", ExchangeRequestStatus.WAITING));

        DatabaseCore.commit();

        repository.updateRequest(request("request-1", "advert-1", ExchangeRequestStatus.INVALIDATED));

        DatabaseCore.getDB().rollback();

        assertEquals(ExchangeRequestStatus.WAITING, repository.findRequestById("request-1").getStatus());
    }

    @Test
    void findHistoryByRequestId_requestWithoutModifications_returnsEmptyList() {
        repository.saveRequest(request("request-1", "advert-1", ExchangeRequestStatus.WAITING));

        assertTrue(repository.findHistoryByRequestId("request-1").isEmpty());
        assertTrue(repository.findHistoryByRequestId("unknown").isEmpty());
        assertTrue(repository.findHistoryByRequestId(null).isEmpty());
    }

    @Test
    void updateRequest_failedTransaction_rollsBackRequestAndHistory() {
        ExchangeRequest original = request("request-1", "advert-1", ExchangeRequestStatus.WAITING);

        original.setLessonDate("2026-12-07");

        ExchangeRequestModification previousModification = new ExchangeRequestModification(Instant.parse("2026-12-01T10:00:00Z")
                .toEpochMilli(), new ExchangeRequestSnapshot(original), new ExchangeRequestSnapshot(original));

        original.setHistory(List.of(previousModification));

        repository.saveRequest(original);
        DatabaseCore.commit();

        ExchangeRequest modified = request("request-1", "advert-1", ExchangeRequestStatus.WAITING);

        modified.setLessonDate("2026-12-14");

        ExchangeRequestModification newModification = new ExchangeRequestModification(Instant.parse("2026-12-02T10:00:00Z")
                .toEpochMilli(), new ExchangeRequestSnapshot(original), new ExchangeRequestSnapshot(modified));

        modified.setHistory(List.of(previousModification, newModification));

        DatabaseTransactionRunner transactions = new DatabaseTransactionRunner();

        assertThrows(IllegalStateException.class, () -> transactions.call(() -> {
            repository.updateRequest(modified);
            throw new IllegalStateException("Errore simulato");
        }));

        ExchangeRequest stored = repository.findRequestById("request-1");

        assertEquals("2026-12-07", stored.getLessonDate());

        List<ExchangeRequestModification> history = repository.findHistoryByRequestId("request-1");

        assertEquals(1, history.size());

        assertEquals(Instant.parse("2026-12-01T10:00:00Z").toEpochMilli(), history.get(0).getModificationDate());
    }
}
