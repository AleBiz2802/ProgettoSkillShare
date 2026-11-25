package it.unibo.author;
import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;

@RemoteServiceRelativePath("author")

public interface AuthorService extends RemoteService {
    /**
     * Ritorna i dati pubblici di un utente
     * @param username la username dell'utente da cercare
     */
    AuthorProfile getAuthorInfo(String username)throws AuthorException;
}
