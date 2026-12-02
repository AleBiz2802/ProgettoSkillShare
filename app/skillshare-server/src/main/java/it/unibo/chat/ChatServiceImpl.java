package it.unibo.chat;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;
import it.unibo.adv.AdvRepository;
import it.unibo.exchange.ExchangeRequestRepository;
import it.unibo.profile.AuthException;
import it.unibo.profile.UserRepository;
import it.unibo.profile.UserSession;

import java.util.ArrayList;
import java.util.List;

/**
 * Implementazione server del servizio di lettura delle chat.
 * <p> Riceve le chiamate RPC dal client e delega la logica applicativa al {@link ChatManager}. </p>
 */
public class ChatServiceImpl extends RemoteServiceServlet implements ChatService {
    private final ChatManager manager;

    /** Crea il {@link ChatManager} con i repository di richieste, annunci e utenti. */
    public ChatServiceImpl() {
        this(new ChatManager(new ExchangeRequestRepository(), new AdvRepository(), new UserRepository()));
    }

    /** Costruttore usato nei test. */
    ChatServiceImpl(ChatManager manager) {
        this.manager = manager;
    }

    /**
     * {@inheritDoc}
     * @implNote legge l'email dell'utente con {@link UserSession#getEmail} e delega a
     * {@link ChatManager#getChats(String)} la lettura delle chat. <br> Se la sessione manca il manager rifiuta la
     * richiesta con {@link AuthException}.
     */
    @Override
    public List<ChatSummary> getChats() throws AuthException {
        return new ArrayList<>(manager.getChats(UserSession.getEmail(getThreadLocalRequest())));
    }   // GWT-RPC serializza solo alcune liste concrete

    /**
     * {@inheritDoc}
     * @implNote legge l'email dell'utente con {@link UserSession#getEmail} e delega a
     * {@link ChatManager#getChat(String, String)} la lettura della chat.
     */
    @Override
    public ChatContent getChat(String username) throws AuthException, ChatException {
        return manager.getChat(UserSession.getEmail(getThreadLocalRequest()), username);
    }
}
