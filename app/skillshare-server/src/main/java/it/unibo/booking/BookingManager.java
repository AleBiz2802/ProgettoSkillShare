package it.unibo.booking;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import it.unibo.adv.AdvArchiveInterface;
import it.unibo.adv.Advert;
import it.unibo.exchange.ExchangeRequest;
import it.unibo.exchange.ExchangeRequestManager;
import it.unibo.exchange.ExchangeRequestRepository;
import it.unibo.profile.AuthException;
import it.unibo.profile.User;
import it.unibo.profile.UserRepository;
import java.time.LocalDateTime;

public class BookingManager {
    private final AdvArchiveInterface archive;
    private final ExchangeRequestRepository exchanges;
    private final UserRepository users;

    private Booking toBooking(ExchangeRequest request, String username,LocalDateTime now) {
        Advert adv = archive.searchAnyAdvertById(request.getAdvertId());
        String advertTitle = adv != null? adv.getTitle(): "Annuncio non disponibile";
        BookingRole role = username.equals(request.getStudentUsername()) ? BookingRole.STUDENT: BookingRole.TEACHER;
        String counterpartyUsername = (role == BookingRole.STUDENT ? request.getTeacherUsername(): request.getStudentUsername());
        BookingStatus status = ExchangeRequestManager.isOpen(request, now)? BookingStatus.ACCEPTED: BookingStatus.COMPLETED;
        return new Booking(request.getId(),request.getAdvertId(),advertTitle,counterpartyUsername,request.getLessonDate(),request.getTimeSlot(), role,status);

    }

    public BookingManager(UserRepository users, AdvArchiveInterface archive,ExchangeRequestRepository exchanges){
        this.archive  = archive;
        this.exchanges = exchanges;
        this.users = users;
    }

    public List<Booking> getAllBookings(String email) throws AuthException{
        User user = users.requireProfile(email);
        List<Booking> allBookings = new ArrayList<Booking>();
        LocalDateTime now = LocalDateTime.now();
        String username = user.getUsername();
        List<ExchangeRequest> userAcceptedExchanges = exchanges.findAcceptedRequestsByUser(username);
        for(ExchangeRequest exchange : userAcceptedExchanges){
                Booking booked = toBooking(exchange,username,now);
                allBookings.add(booked);
        } 
        return allBookings;

    }

    public List<String> getChatContacts(String email)throws AuthException {

        User user = users.requireProfile(email);
        String username = user.getUsername();
        Set<String> contacts = new TreeSet<>();
        List<ExchangeRequest> allExchanges = exchanges.findRequestsByUser(username);
        for(ExchangeRequest request : allExchanges){
            String counterparty = username.equals(request.getStudentUsername())? request.getTeacherUsername(): request.getStudentUsername();
            contacts.add(counterparty);
        }
        return new ArrayList<>(contacts);
    }

}


