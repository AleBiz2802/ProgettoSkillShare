package it.unibo.booking;

import java.util.HashSet;
import java.util.Set;
import java.util.Collections;

import it.unibo.exchange.Lesson;


public final class BookingSearchCriteria {

    private final Set<BookingRole> roles;
    private final Set<BookingStatus> statuses;
    private final Set<String> usernames;
    private final Set<String> advertIds;

    private final String startDate;
    private final String endDate;

    public BookingSearchCriteria(Set<BookingRole> roles,Set<BookingStatus> statuses,Set<String> usernames,Set<String> advertIds,String startDate,String endDate) {

        this.roles = roles == null? Collections.emptySet() : Collections.unmodifiableSet(new HashSet<>(roles));
        this.statuses = statuses == null? Collections.emptySet() : Collections.unmodifiableSet(new HashSet<>(statuses));
        this.usernames = usernames == null? Collections.emptySet() : Collections.unmodifiableSet(new HashSet<>(usernames));
        this.advertIds = advertIds == null? Collections.emptySet() : Collections.unmodifiableSet(new HashSet<>(advertIds));
        this.startDate = startDate;
        this.endDate = endDate;

        if (startDate != null && Lesson.weekdayOf(startDate) == null) {
            throw new IllegalArgumentException("Data iniziale non valida");
        }

        if (endDate != null && Lesson.weekdayOf(endDate) == null) {
            throw new IllegalArgumentException("Data finale non valida");
        }

        if (startDate != null && endDate != null
                && startDate.compareTo(endDate) > 0) {
            throw new IllegalArgumentException("Intervallo di date non valido");
        }
    }

    public static BookingSearchCriteria empty() {
        return new BookingSearchCriteria(Set.of(),Set.of(),Set.of(),Set.of(),null,null);
    }

    // GETTER
    public Set<BookingRole> getRoles() {
        return roles;
    }

    public Set<BookingStatus> getStatuses() {
        return statuses;
    }

    public Set<String> getUsernames() {
        return usernames;
    }

    public Set<String> getAdvertIds() {
        return advertIds;
    }

    public String getStartDate() {
        return startDate;
    }

    public String getEndDate() {
        return endDate;
    }
}