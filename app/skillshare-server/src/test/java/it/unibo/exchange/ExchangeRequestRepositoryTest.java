
package it.unibo.exchange;

import it.unibo.database.DatabaseCore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
    private static ExchangeRequest request(
            String id,
            String advertId,
            ExchangeRequestStatus status) {

        ExchangeRequest request = new ExchangeRequest();
        request.setId(id);
        request.setAdvertId(advertId);
        request.setStatus(status);

        return request;
    }

    @Test
    void saveRequest_validRequest_canBeRetrieved() {

        repository.saveRequest(
                request("request-1", "advert-1", ExchangeRequestStatus.WAITING)
        );

        ExchangeRequest result = repository.findRequestById("request-1");

        assertNotNull(result);
        assertEquals("advert-1", result.getAdvertId());
        assertEquals(ExchangeRequestStatus.WAITING, result.getStatus());
    }

    @Test
    void saveRequest_duplicateId_throwsException() {

        repository.saveRequest(
                request("request-1", "advert-1", ExchangeRequestStatus.WAITING)
        );

        assertThrows(IllegalArgumentException.class, () ->
                repository.saveRequest(
                        request("request-1", "advert-2", ExchangeRequestStatus.WAITING)
                )
        );

        assertEquals(
                "advert-1",
                repository.findRequestById("request-1").getAdvertId()
        );
    }

    @Test
    void findRequestById_unknownId_returnsNull() {

        assertNull(repository.findRequestById("unknown"));
        assertNull(repository.findRequestById(null));
    }

    @Test
    void updateRequest_changesStatus() {

        repository.saveRequest(
                request("request-1", "advert-1", ExchangeRequestStatus.WAITING)
        );

        ExchangeRequest modified =
                request("request-1", "advert-1", ExchangeRequestStatus.INVALIDATED);

        repository.updateRequest(modified);

        assertEquals(
                ExchangeRequestStatus.INVALIDATED,
                repository.findRequestById("request-1").getStatus()
        );
    }

    @Test
    void updateRequest_unknownId_throwsException() {

        assertThrows(IllegalArgumentException.class, () ->
                repository.updateRequest(
                        request("unknown", "advert-1", ExchangeRequestStatus.WAITING)
                )
        );

        assertNull(repository.findRequestById("unknown"));
    }

    @Test
    void findRequestsByAdvertId_returnsOnlyMatchingAdvert() {

        repository.saveRequest(
                request("request-1", "advert-1", ExchangeRequestStatus.WAITING)
        );

        repository.saveRequest(
                request("request-2", "advert-1", ExchangeRequestStatus.INVALIDATED)
        );

        repository.saveRequest(
                request("request-3", "advert-2", ExchangeRequestStatus.WAITING)
        );

        List<ExchangeRequest> results =
                repository.findRequestsByAdvertId("advert-1");

        assertEquals(2, results.size());

        assertTrue(results.stream()
                .allMatch(r -> "advert-1".equals(r.getAdvertId())));
    }

    @Test
    void findPendingRequestsByAdvertId_filtersByAdvertAndStatus() {

        repository.saveRequest(
                request("request-1", "advert-1", ExchangeRequestStatus.WAITING)
        );

        repository.saveRequest(
                request("request-2", "advert-1", ExchangeRequestStatus.ACCEPTED)
        );

        repository.saveRequest(
                request("request-3", "advert-2", ExchangeRequestStatus.WAITING)
        );

        List<ExchangeRequest> results =
                repository.findPendingRequestsByAdvertId("advert-1");

        assertEquals(1, results.size());
        assertEquals("request-1", results.get(0).getId());
    }

    private static ExchangeRequest between(String id, String requester, String recipient, ExchangeRequestStatus status) {
        ExchangeRequest request = request(id, "advert-1", status);
        request.setRequesterUsername(requester);
        request.setRecipientUsername(recipient);
        return request;
    }

    @Test
    void findAcceptedRequestsByUser_userInAnyRole_returnsOnlyAcceptedRequestsOfThatUser() {
        repository.saveRequest(between("request-1", "anna", "luca", ExchangeRequestStatus.ACCEPTED));
        repository.saveRequest(between("request-2", "luca", "anna", ExchangeRequestStatus.ACCEPTED));
        repository.saveRequest(between("request-3", "anna", "luca", ExchangeRequestStatus.WAITING));
        repository.saveRequest(between("request-4", "marco", "luca", ExchangeRequestStatus.ACCEPTED));

        List<ExchangeRequest> results = repository.findAcceptedRequestsByUser("anna");

        assertEquals(Set.of("request-1", "request-2"), Set.copyOf(results.stream().map(ExchangeRequest::getId).toList()));
    }

    @Test
    void findAcceptedRequestsByUser_nullUsername_returnsEmptyList() {
        repository.saveRequest(between("request-1", "anna", "luca", ExchangeRequestStatus.ACCEPTED));

        assertTrue(repository.findAcceptedRequestsByUser(null).isEmpty());
    }

    @Test
    void updateRequest_rollbackRestoresOriginalStatus() {

        repository.saveRequest(
                request("request-1", "advert-1", ExchangeRequestStatus.WAITING)
        );

        DatabaseCore.commit();

        repository.updateRequest(
                request("request-1", "advert-1", ExchangeRequestStatus.INVALIDATED)
        );

        DatabaseCore.getDB().rollback();

        assertEquals(
                ExchangeRequestStatus.WAITING,
                repository.findRequestById("request-1").getStatus()
        );
    }
}
