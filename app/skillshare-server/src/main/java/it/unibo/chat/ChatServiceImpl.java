package it.unibo.chat;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;
import it.unibo.adv.AdvRepository;
import it.unibo.database.DatabaseTransactionRunner;
import it.unibo.exchange.ExchangeRequestRepository;
import it.unibo.profile.AuthException;
import it.unibo.profile.UserRepository;
import it.unibo.profile.UserSession;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Implementazione server del servizio delle chat.
 * <p> Riceve le chiamate RPC dal client e delega la logica applicativa al {@link ChatManager}. </p>
 */
public class ChatServiceImpl extends RemoteServiceServlet implements ChatService {
    /** Durata massima con cui {@link #waitForUpdates} tiene aperta la chiamata */
    private static final Duration WAIT_TIMEOUT = Duration.ofSeconds(25);
    private final ChatManager manager;

    /**
     * Crea il {@link ChatManager} con i repository di richieste, messaggi, letture, annunci e utenti, un
     * {@link DatabaseTransactionRunner} e {@link ChatEvents#INSTANCE}.
     */
    public ChatServiceImpl() {
        this(new ChatManager(new ExchangeRequestRepository(), new ChatMessageRepository(), new ChatReadRepository(), new AdvRepository(),
                new UserRepository(), new DatabaseTransactionRunner(), ChatEvents.INSTANCE, WAIT_TIMEOUT));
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

    /**
     * {@inheritDoc}
     * @implNote legge l'email dell'utente con {@link UserSession#getEmail} e delega a
     * {@link ChatManager#sendMessage(String, String, String)} l'invio. <br> Il mittente è sempre l'utente della
     * sessione.
     */
    @Override
    public ChatMessage sendMessage(String username, String text) throws AuthException, ChatException {
        return manager.sendMessage(UserSession.getEmail(getThreadLocalRequest()), username, text);
    }

    /**
     * {@inheritDoc}
     * @implNote legge l'email dell'utente con {@link UserSession#getEmail} e delega a
     * {@link ChatManager#waitForUpdates(String, String, Date)} l'attesa, durante la quale la chiamata resta aperta.
     */
    @Override
    public ChatUpdate waitForUpdates(String username, Date since) throws AuthException, ChatException {
        return manager.waitForUpdates(UserSession.getEmail(getThreadLocalRequest()), username, since);
    }

    /**
     * {@inheritDoc}
     * @implNote legge l'email dell'utente con {@link UserSession#getEmail} e delega a
     * {@link ChatManager#markRead(String, String)} la registrazione della lettura.
     */
    @Override
    public void markRead(String username) throws AuthException, ChatException {
        manager.markRead(UserSession.getEmail(getThreadLocalRequest()), username);
    }
}
