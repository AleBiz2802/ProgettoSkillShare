package it.unibo.booking;

import java.util.ArrayList;
import java.util.List;
import java.util.Comparator;

/** Gestisce il filtraggio e l'ordinamento delle prenotazioni. */
public final class BookingFilter {

    private BookingFilter() {}

    public static boolean matches(Booking booking, BookingSearchCriteria criteria) {

        /* Filtraggio secondo ruolo */
        if (!criteria.getRoles().isEmpty()&& !criteria.getRoles().contains(booking.getRole())) {
            return false;
        }
        /* Filtraggio secondo lo stato */
        if (!criteria.getStatuses().isEmpty()&& !criteria.getStatuses().contains(booking.getStatus())) {
            return false;
        }
        /* Filtraggio secondo utente */
        if (!criteria.getUsernames().isEmpty()&& !criteria.getUsernames().contains(booking.getCounterpartyUsername())) {
            return false;
        }
        /* Filtraggio secondo annuncio */
        if (!criteria.getAdvertIds().isEmpty() && !criteria.getAdvertIds().contains(booking.getAdvertId())) {
            return false;
        }

        String lessonDate = booking.getLessonDate();
        /* Filtraggio secondo le date */
        if (criteria.getStartDate() != null && lessonDate.compareTo(criteria.getStartDate()) < 0) {
            return false;
        }
        if (criteria.getEndDate() != null&& lessonDate.compareTo(criteria.getEndDate()) > 0) {
            return false;
        } 
        return true;
    }

    public static List<Booking> filter(List<Booking> bookings,BookingSearchCriteria criteria) {

        List<Booking> filteredBookings = new ArrayList<>();

        for(Booking booking : bookings){
            if(matches(booking,criteria)){
                filteredBookings.add(booking);
            }
        }
        Comparator<Booking> comparator = Comparator.comparing(Booking::getLessonDate).thenComparingInt(booking -> booking.getTimeSlot().getStartTime());
        filteredBookings.sort(comparator);
        return filteredBookings;
    }
}