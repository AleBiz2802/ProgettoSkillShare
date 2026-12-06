package it.unibo.exchange;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExchangeRequestErrorTest {
    private static ExchangeRequest requestWith(ExchangeRequestStatus status) {
        UpdateReason reason = Arrays.stream(UpdateReason.values())
                .filter(candidate -> candidate.getStatus() == status)
                .findFirst()
                .orElseThrow();
        ExchangeRequest request = new ExchangeRequest();
        request.record(new ExchangeRequestUpdate(new Date(), reason));
        return request;
    }

    @Test
    void blockedBy_rejectedRequest_returnsRequestRejected() {
        assertEquals(ExchangeRequestError.REQUEST_REJECTED, ExchangeRequestError.blockedBy(requestWith(ExchangeRequestStatus.REJECTED)));
    }
    @ParameterizedTest
    @EnumSource(value = ExchangeRequestStatus.class, names = {"WAITING", "INVALIDATED", "ACCEPTED"})
    void blockedBy_openRequest_returnsOpenRequestExists(ExchangeRequestStatus status) {
        assertEquals(ExchangeRequestError.OPEN_REQUEST_EXISTS, ExchangeRequestError.blockedBy(requestWith(status)));
    }
}