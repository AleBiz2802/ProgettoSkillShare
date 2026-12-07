package it.unibo.review;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import it.unibo.exchange.ExchangeRequest;
import it.unibo.exchange.ExchangeRequestStatus;

public final class ReviewEligibilityValidator {

    private ReviewEligibilityValidator() {
    }

    /** Verifica che siano trascorse almeno 24 ore dal termine della prestazione. */
    private static boolean isReviewable(ExchangeRequest exchange,ZonedDateTime now) {

        LocalDate lessonDate = LocalDate.parse(exchange.getLessonDate());

        LocalDateTime lessonEnd = lessonDate
            .atStartOfDay()
            .plusMinutes(exchange.getTimeSlot().getEndTime());

        ZonedDateTime reviewAvailableAt = lessonEnd
            .atZone(ZoneId.of("Europe/Rome"))
            .plusHours(24);

        return !now.isBefore(reviewAvailableAt);
    }
        public static List<ReviewError> validate(ExchangeRequest exchange,String advertId,String username) throws ReviewException {

        return validate(exchange,advertId,username,ZonedDateTime.now(ZoneId.of("Europe/Rome")));
    }
    public static List<ReviewError> validate(ExchangeRequest exchange,String advertId,String username,ZonedDateTime now) throws ReviewException {

        List<ReviewError> errors = new ArrayList<>();

        if (exchange == null) {
            errors.add(ReviewError.EXCHANGE_NOT_FOUND);
            return errors;
        }

        if (!username.equals(exchange.getStudentUsername())) {
            errors.add(ReviewError.EXCHANGE_NOT_AUTHORIZED);
        }

        if (!advertId.equals(exchange.getAdvertId())) {
            errors.add(ReviewError.EXCHANGE_ADVERT_MISMATCH);
        }

        if (exchange.isReviewed()) {
            errors.add(ReviewError.EXCHANGE_ALREADY_REVIEWED);
        }
        if (exchange.getStatus() != ExchangeRequestStatus.ACCEPTED) {
            errors.add(ReviewError.EXCHANGE_NOT_ACCEPTED);
        }
        if (exchange.getLesson() == null) {
            errors.add(ReviewError.INVALID_LESSON);

        }
        else if (!isReviewable(exchange, now)) {
            errors.add(ReviewError.EXCHANGE_NOT_REVIEWABLE_YET);
        }

        return errors;
    }
}
