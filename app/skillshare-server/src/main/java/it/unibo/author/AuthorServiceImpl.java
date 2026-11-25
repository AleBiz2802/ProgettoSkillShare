package it.unibo.author;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;



public class AuthorServiceImpl extends RemoteServiceServlet implements AuthorService {
    private final AuthorManager manager;

    public AuthorServiceImpl(AuthorManager authorManager){
        this.manager = authorManager;
    }

    @Override
    public AuthorProfile getAuthorInfo(String username) throws AuthorException {
        return this.manager.getAuthorInfo(username);
    }
    
}
