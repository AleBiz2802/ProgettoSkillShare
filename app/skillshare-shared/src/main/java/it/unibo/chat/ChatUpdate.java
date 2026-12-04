package it.unibo.chat;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Messaggi nuovi della chat aperta, restituiti da {@link ChatService#waitForUpdates(String, Date)}. */
public class ChatUpdate implements Serializable {
    /** Nuovi messaggi, in ordine di invio. */
    private List<ChatMessage> messages = new ArrayList<>();
    /** Istante della lettura sul server. */
    private Date since;

    public ChatUpdate() {
    }

    /**
     * @param messages i nuovi messaggi, in ordine di invio
     * @param since    istante della lettura sul server
     */
    public ChatUpdate(List<ChatMessage> messages, Date since) {
        this.messages = new ArrayList<>(messages);
        this.since = since;
    }

    /** @return i nuovi messaggi, in ordine di invio */
    public List<ChatMessage> getMessages() {
        return messages;
    }

    /** @return l'istante della lettura sul server */
    public Date getSince() {
        return since;
    }
}
