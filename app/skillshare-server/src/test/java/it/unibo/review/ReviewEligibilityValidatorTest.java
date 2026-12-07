package it.unibo.review;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Date;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unibo.adv.TimeSlot;
import it.unibo.adv.Weekday;
import it.unibo.exchange.ExchangeRequest;
import it.unibo.exchange.ExchangeRequestUpdate;
import it.unibo.exchange.UpdateReason;

import static org.junit.jupiter.api.Assertions.*;

class ReviewEligibilityValidatorTest {

    private static final String ADVERT_ID = "adv-1";
    private static final String STUDENT = "studente";
    private static final String TEACHER = "insegnante";
    private static final ZoneId ZONE = ZoneId.of("Europe/Rome");

    private static final ZonedDateTime LESSON_END =
            ZonedDateTime.of(2026, 11, 2, 11, 0, 0, 0, ZONE);

    private static final ZonedDateTime NOW = LESSON_END.plusHours(48);

    private ExchangeRequest exchange;

    @BeforeEach
    void setUp() {
        exchange = new ExchangeRequest();

        exchange.setId("exchange-1");
        exchange.setAdvertId(ADVERT_ID);
        exchange.setStudentUsername(STUDENT);
        exchange.setTeacherUsername(TEACHER);
        exchange.setLessonDate("2026-11-02");

        exchange.setTimeSlot(
            new TimeSlot(Weekday.MONDAY, 600, 660)
        );

        exchange.record(
            new ExchangeRequestUpdate(Date.from(LESSON_END.minusDays(2).toInstant()),UpdateReason.ACCEPTED));

        exchange.setReviewed(false);
}

    @Test
    void validate_eligibleExchange_returnsNoErrors() throws ReviewException {

        assertTrue(
            ReviewEligibilityValidator.validate(
                exchange, ADVERT_ID, STUDENT,NOW
            ).isEmpty()
        );
    }

    @Test
    void validate_nullExchange_returnsExchangeNotFound() throws ReviewException  {

        assertEquals(
            List.of(ReviewError.EXCHANGE_NOT_FOUND),
            ReviewEligibilityValidator.validate(
                null, ADVERT_ID, STUDENT,NOW
            )
        );
    }

    @Test
    void validate_teacher_returnsNotAuthorized() throws ReviewException{

        assertEquals(
            List.of(ReviewError.EXCHANGE_NOT_AUTHORIZED),
            ReviewEligibilityValidator.validate(
                exchange, ADVERT_ID, TEACHER,NOW
            )
        );
    }

    @Test
    void validate_unrelatedUser_returnsNotAuthorized() throws ReviewException{

        assertEquals(
            List.of(ReviewError.EXCHANGE_NOT_AUTHORIZED),
            ReviewEligibilityValidator.validate(
                exchange, ADVERT_ID, "altroUtente",NOW
            )
        );
    }

    @Test
    void validate_differentAdvert_returnsAdvertMismatch() throws ReviewException{

        assertEquals(
            List.of(ReviewError.EXCHANGE_ADVERT_MISMATCH),
            ReviewEligibilityValidator.validate(
                exchange, "adv-2", STUDENT,NOW
            )
        );
    }

    @Test
    void validate_alreadyReviewed_returnsAlreadyReviewed() throws ReviewException {

        exchange.setReviewed(true);

        assertEquals(
            List.of(ReviewError.EXCHANGE_ALREADY_REVIEWED),
            ReviewEligibilityValidator.validate(
                exchange, ADVERT_ID, STUDENT,NOW
            )
        );
    }

    @Test
    void validate_multipleErrors_returnsAllErrors() throws ReviewException {

        exchange.setReviewed(true);

        assertEquals(
            List.of(
                ReviewError.EXCHANGE_NOT_AUTHORIZED,
                ReviewError.EXCHANGE_ADVERT_MISMATCH,
                ReviewError.EXCHANGE_ALREADY_REVIEWED
            ),
            ReviewEligibilityValidator.validate(
                exchange, "adv-2", TEACHER,NOW
            )
        );
    }
    @Test
    void validate_lessonNotEnded_returnsNotReviewableYet() throws ReviewException {

        List<ReviewError> errors =
            ReviewEligibilityValidator.validate(
                exchange,
                ADVERT_ID,
                STUDENT,
                LESSON_END.minusHours(1)
            );

        assertEquals(
            List.of(ReviewError.EXCHANGE_NOT_REVIEWABLE_YET),
            errors
        );
    }
    @Test
    void validate_lessThan24Hours_returnsNotReviewableYet() throws ReviewException {

        List<ReviewError> errors =
            ReviewEligibilityValidator.validate(
                exchange,
                ADVERT_ID,
                STUDENT,
                LESSON_END.plusHours(24).minusMinutes(1)
            );

        assertEquals(
            List.of(ReviewError.EXCHANGE_NOT_REVIEWABLE_YET),
            errors
        );
    }
    @Test
    void validate_exactly24Hours_returnsNoErrors() throws ReviewException {

        assertTrue(
            ReviewEligibilityValidator.validate(
                exchange,
                ADVERT_ID,
                STUDENT,
                LESSON_END.plusHours(24)
            ).isEmpty()
        );
    }
    @Test
    void validate_moreThan24Hours_returnsNoErrors() throws ReviewException {

        assertTrue(
            ReviewEligibilityValidator.validate(
                exchange,
                ADVERT_ID,
                STUDENT,
                LESSON_END.plusHours(25)
            ).isEmpty()
        );
    }
    @Test
    void validate_oneYearAfterLesson_returnsNoErrors() throws ReviewException {

        assertTrue(
            ReviewEligibilityValidator.validate(
                exchange,
                ADVERT_ID,
                STUDENT,
                LESSON_END.plusYears(1)
            ).isEmpty()
        );
    }
    @Test
void validate_missingLessonDate_returnsInvalidLesson() throws ReviewException {

    exchange.setLessonDate(null);

    assertEquals(
        List.of(ReviewError.INVALID_LESSON),
        ReviewEligibilityValidator.validate(
            exchange, ADVERT_ID, STUDENT, NOW
        )
    );
}
@Test
void validate_missingTimeSlot_returnsInvalidLesson() throws ReviewException {

    exchange.setTimeSlot(null);

    assertEquals(
        List.of(ReviewError.INVALID_LESSON),
        ReviewEligibilityValidator.validate(
            exchange, ADVERT_ID, STUDENT, NOW
        )
    );
}
@Test
void validate_invalidLessonDate_returnsInvalidLesson() throws ReviewException {

    exchange.setLessonDate("2026-11-32");

    assertEquals(
        List.of(ReviewError.INVALID_LESSON),
        ReviewEligibilityValidator.validate(
            exchange, ADVERT_ID, STUDENT, NOW
        )
    );
}
@Test
void validate_cancelledExchange_returnsNotAccepted() throws ReviewException {

    exchange.record(
        new ExchangeRequestUpdate(
            Date.from(LESSON_END.minusHours(2).toInstant()),
            UpdateReason.REJECTED
        )
    );

    assertEquals(
        List.of(ReviewError.EXCHANGE_NOT_ACCEPTED),
        ReviewEligibilityValidator.validate(
            exchange, ADVERT_ID, STUDENT, NOW
        )
    );
}
@Test
void validate_pendingExchange_returnsNotAccepted() throws ReviewException {

    ExchangeRequest pending = new ExchangeRequest();

    pending.setAdvertId(ADVERT_ID);
    pending.setStudentUsername(STUDENT);
    pending.setTeacherUsername(TEACHER);
    pending.setLessonDate(exchange.getLessonDate());
    pending.setTimeSlot(exchange.getTimeSlot());

    pending.record(
        new ExchangeRequestUpdate(
            Date.from(LESSON_END.minusDays(2).toInstant()),
            UpdateReason.SENT
        )
    );

    assertEquals(
        List.of(ReviewError.EXCHANGE_NOT_ACCEPTED),
        ReviewEligibilityValidator.validate(
            pending, ADVERT_ID, STUDENT, NOW
        )
    );
}
}