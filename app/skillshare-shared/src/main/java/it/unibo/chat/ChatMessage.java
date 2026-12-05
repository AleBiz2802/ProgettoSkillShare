package it.unibo.chat;

import java.io.Serializable;
import java.util.Date;

/** Messaggio scritto da un utente a un altro nella loro chat. */
public class ChatMessage implements Serializable {
    private static final long serialVersionUID = 110L;
    private String id;
    private String senderUsername;
    private String recipientUsername;
    private String text;
    private Date sentAt;

    /** Costruttore necessario per la serializzazione GWT-RPC. */
    public ChatMessage() {
    }

    /**
     * @param id                identificativo del messaggio
     * @param senderUsername    username del mittente
     * @param recipientUsername username del destinatario
     * @param text              testo del messaggio
     * @param sentAt            istante di invio
     */
    public ChatMessage(String id, String senderUsername, String recipientUsername, String text, Date sentAt) {
        this.id = id;
        this.senderUsername = senderUsername;
        this.recipientUsername = recipientUsername;
        this.text = text;
        this.sentAt = sentAt;
    }

    public String getId() {
        return id;
    }

    /** @return lo username del mittente */
    public String getSenderUsername() {
        return senderUsername;
    }

    /** @return lo username del destinatario */
    public String getRecipientUsername() {
        return recipientUsername;
    }

    public String getText() {
        return text;
    }

    /** @return l'istante di invio, assegnato dal server */
    public Date getSentAt() {
        return sentAt;
    }
}
