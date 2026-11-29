package it.unibo.author;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;
import it.unibo.profile.UserRepository;

public class AuthorServiceImpl extends RemoteServiceServlet implements AuthorService {
    private final AuthorManager manager;

    public AuthorServiceImpl(){
        this(new AuthorManager(new UserRepository()));
    }
    public AuthorServiceImpl(AuthorManager authorManager){
        this.manager = authorManager;
    }

    @Override
    public AuthorProfile getAuthorInfo(String username) throws AuthorException {
        return this.manager.getAuthorInfo(username);
    }
    
}
