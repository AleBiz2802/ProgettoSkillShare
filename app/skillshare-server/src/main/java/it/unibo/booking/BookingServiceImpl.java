package it.unibo.booking;

import java.util.List;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;
import it.unibo.adv.AdvRepository;
import it.unibo.exchange.ExchangeRequestRepository;
import it.unibo.profile.AuthException;
import it.unibo.profile.UserRepository;
import it.unibo.profile.UserSession;

public class BookingServiceImpl extends RemoteServiceServlet implements BookingService {

    private final BookingManager manager;

    public BookingServiceImpl(){
        this(new BookingManager(new UserRepository(), new AdvRepository(),new ExchangeRequestRepository()));
    }
    public BookingServiceImpl(BookingManager manager){
        this.manager = manager;
    }

    @Override
    public List<Booking> getAllBookings() throws AuthException {
        return manager.getAllBookings(UserSession.getEmail(getThreadLocalRequest()));
    }

    @Override
    public List<String> getChatContacts() throws AuthException {
        return manager.getChatContacts(UserSession.getEmail(getThreadLocalRequest()));
    }
    
}
