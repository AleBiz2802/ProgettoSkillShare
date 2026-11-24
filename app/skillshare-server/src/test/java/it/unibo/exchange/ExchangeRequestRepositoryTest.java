
package it.unibo.exchange;

import it.unibo.database.DatabaseCore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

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
                request("request-1", "advert-1", ExchangeRequestStatus.ATTESA)
        );

        ExchangeRequest result = repository.findRequestById("request-1");

        assertNotNull(result);
        assertEquals("advert-1", result.getAdvertId());
        assertEquals(ExchangeRequestStatus.ATTESA, result.getStatus());
    }

    @Test
    void saveRequest_duplicateId_throwsException() {

        repository.saveRequest(
                request("request-1", "advert-1", ExchangeRequestStatus.ATTESA)
        );

        assertThrows(IllegalArgumentException.class, () ->
                repository.saveRequest(
                        request("request-1", "advert-2", ExchangeRequestStatus.ATTESA)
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
                request("request-1", "advert-1", ExchangeRequestStatus.ATTESA)
        );

        ExchangeRequest modified =
                request("request-1", "advert-1", ExchangeRequestStatus.INVALIDATA);

        repository.updateRequest(modified);

        assertEquals(
                ExchangeRequestStatus.INVALIDATA,
                repository.findRequestById("request-1").getStatus()
        );
    }

    @Test
    void updateRequest_unknownId_throwsException() {

        assertThrows(IllegalArgumentException.class, () ->
                repository.updateRequest(
                        request("unknown", "advert-1", ExchangeRequestStatus.ATTESA)
                )
        );

        assertNull(repository.findRequestById("unknown"));
    }

    @Test
    void findRequestsByAdvertId_returnsOnlyMatchingAdvert() {

        repository.saveRequest(
                request("request-1", "advert-1", ExchangeRequestStatus.ATTESA)
        );

        repository.saveRequest(
                request("request-2", "advert-1", ExchangeRequestStatus.INVALIDATA)
        );

        repository.saveRequest(
                request("request-3", "advert-2", ExchangeRequestStatus.ATTESA)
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
                request("request-1", "advert-1", ExchangeRequestStatus.ATTESA)
        );

        repository.saveRequest(
                request("request-2", "advert-1", ExchangeRequestStatus.ACCETTATA)
        );

        repository.saveRequest(
                request("request-3", "advert-2", ExchangeRequestStatus.ATTESA)
        );

        List<ExchangeRequest> results =
                repository.findPendingRequestsByAdvertId("advert-1");

        assertEquals(1, results.size());
        assertEquals("request-1", results.get(0).getId());
    }

    @Test
    void updateRequest_rollbackRestoresOriginalStatus() {

        repository.saveRequest(
                request("request-1", "advert-1", ExchangeRequestStatus.ATTESA)
        );

        DatabaseCore.commit();

        repository.updateRequest(
                request("request-1", "advert-1", ExchangeRequestStatus.INVALIDATA)
        );

        DatabaseCore.getDB().rollback();

        assertEquals(
                ExchangeRequestStatus.ATTESA,
                repository.findRequestById("request-1").getStatus()
        );
    }
}
