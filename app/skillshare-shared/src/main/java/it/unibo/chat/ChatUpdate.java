package it.unibo.chat;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Novità dell'utente, restituite da {@link ChatService#waitForUpdates(String, Date)}: i messaggi nuovi della chat
 * aperta e se c'è almeno una chat non letta.
 */
public class ChatUpdate implements Serializable {
    /** Nuovi messaggi, in ordine di invio. */
    private List<ChatMessage> messages = new ArrayList<>();
    /** Istante della lettura sul server. */
    private Date since;
    /** {@code true} se almeno una chat dell'utente non è letta. */
    private boolean unread;

    public ChatUpdate() {
    }

    /**
     * @param messages i nuovi messaggi, in ordine di invio
     * @param since    istante della lettura sul server
     * @param unread   {@code true} se almeno una chat dell'utente non è letta
     */
    public ChatUpdate(List<ChatMessage> messages, Date since, boolean unread) {
        this.messages = new ArrayList<>(messages);
        this.since = since;
        this.unread = unread;
    }

    /** @return i nuovi messaggi, in ordine di invio */
    public List<ChatMessage> getMessages() {
        return messages;
    }

    /** @return l'istante della lettura sul server */
    public Date getSince() {
        return since;
    }

    /** @return {@code true} se almeno una chat dell'utente non è letta */
    public boolean isUnread() {
        return unread;
    }
}
