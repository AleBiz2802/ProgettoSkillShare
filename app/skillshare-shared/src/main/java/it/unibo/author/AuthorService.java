package it.unibo.author;
import java.util.List;
import it.unibo.exchange.ExchangeHistoryEvent;

import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;

@RemoteServiceRelativePath("author")

public interface AuthorService extends RemoteService {
    /**
     * Ritorna i dati pubblici di un utente
     * @param username la username dell'utente da cercare
     * @return il profilo dell'autore
     */
    AuthorProfile getAuthorInfo(String username)throws AuthorException;

    /**
     * Ritorna gli scambi che sono state fatte con l'utente
     * @param username la username dell'utente da cercare
     * @return la lista degli scambi fatti.
     */
    List<ExchangeHistoryEvent> getExchangeHistory(String username)throws AuthorException;
}
