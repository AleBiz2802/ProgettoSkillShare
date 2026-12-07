package it.unibo.exchange;

import it.unibo.database.DatabaseTransactionRunner;
import it.unibo.database.DatabaseCore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Set;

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
        UpdateReason reason = Arrays.stream(UpdateReason.values())
                .filter(candidate -> candidate.getStatus() == status)
                .findFirst()
                .orElseThrow();
        request.record(new ExchangeRequestUpdate(new Date(1000), reason));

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
    void findRequestsByStatus_requestsOfAnyAdvert_returnsOnlyRequestsWithThatStatus() {
        repository.saveRequest(request("request-1", "advert-1", ExchangeRequestStatus.WAITING));
        repository.saveRequest(request("request-2", "advert-2", ExchangeRequestStatus.WAITING));
        repository.saveRequest(request("request-3", "advert-1", ExchangeRequestStatus.INVALIDATED));
        repository.saveRequest(request("request-4", "advert-1", ExchangeRequestStatus.ACCEPTED));

        assertEquals(Set.of("request-1", "request-2"), idsOf(repository.findRequestsByStatus(ExchangeRequestStatus.WAITING)));
    }
    @Test
    void findRequestsByStatus_nullStatus_returnsEmptyList() {
        repository.saveRequest(request("request-1", "advert-1", ExchangeRequestStatus.WAITING));
        assertTrue(repository.findRequestsByStatus(null).isEmpty());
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
    void findRequestById_requestWithUpdates_returnsThemInOrderOfRecording() {
        ExchangeRequest request = request("request-1", "advert-1", ExchangeRequestStatus.WAITING);
        request.record(new ExchangeRequestUpdate(new Date(2000), UpdateReason.MODIFIED));
        request.record(new ExchangeRequestUpdate(new Date(3000), UpdateReason.ACCEPTED));
        repository.saveRequest(request);

        ExchangeRequest stored = repository.findRequestById("request-1");

        assertEquals(List.of(UpdateReason.SENT, UpdateReason.MODIFIED, UpdateReason.ACCEPTED), stored.getUpdates()
                .stream()
                .map(ExchangeRequestUpdate::getReason)
                .toList());
        assertEquals(new Date(1000), stored.getSentAt());
        assertEquals(new Date(3000), stored.getUpdatedAt());
        assertEquals(ExchangeRequestStatus.ACCEPTED, stored.getStatus());
    }

    @Test
    void updateRequest_failedTransaction_rollsBackRequestAndUpdates() {
        ExchangeRequest original = request("request-1", "advert-1", ExchangeRequestStatus.WAITING);

        original.setLessonDate("2026-12-07");

        repository.saveRequest(original);
        DatabaseCore.commit();

        ExchangeRequest modified = request("request-1", "advert-1", ExchangeRequestStatus.WAITING);

        modified.setLessonDate("2026-12-14");
        modified.record(new ExchangeRequestUpdate(new Date(2000), UpdateReason.MODIFIED));

        DatabaseTransactionRunner transactions = new DatabaseTransactionRunner();

        assertThrows(IllegalStateException.class, () -> transactions.call(() -> {
            repository.updateRequest(modified);
            throw new IllegalStateException("Errore simulato");
        }));

        ExchangeRequest stored = repository.findRequestById("request-1");

        assertEquals("2026-12-07", stored.getLessonDate());
        assertEquals(1, stored.getUpdates().size());
    }
}
