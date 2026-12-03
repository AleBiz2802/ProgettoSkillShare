package it.unibo.author;

import java.util.List;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;

import it.unibo.adv.AdvRepository;
import it.unibo.exchange.ExchangeHistoryEvent;
import it.unibo.exchange.ExchangeRequestRepository;
import it.unibo.profile.UserRepository;
import it.unibo.review.ReviewRepository;

public class AuthorServiceImpl extends RemoteServiceServlet implements AuthorService {
    private final AuthorManager manager;

    public AuthorServiceImpl(){
        this(
            new AuthorManager(
            new UserRepository(), new AdvRepository(), new ReviewRepository(),new ExchangeRequestRepository(),new AdvRepository()));
    }
    public AuthorServiceImpl(AuthorManager authorManager){
        this.manager = authorManager;
    }

    @Override
    public AuthorProfile getAuthorInfo(String username) throws AuthorException {
        return this.manager.getAuthorInfo(username);
    }

    @Override
    public List<ExchangeHistoryEvent> getExchangeHistory(String username)throws AuthorException {
        return manager.getExchangeHistory(username);
    }
    
}
