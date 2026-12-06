package it.unibo.chat;

import java.io.Serializable;

/** Voce dell'elenco delle chat dell'utente: identifica la chat con l'altro utente e dice se ha novità non lette. */
public class ChatSummary implements Serializable {
    /** Username dell'altro utente della chat. */
    private String username;
    /** {@code true} se la chat ha messaggi o aggiornamenti non letti. */
    private boolean unread;

    public ChatSummary() {
    }

    /**
     * @param username username dell'altro utente della chat
     * @param unread   {@code true} se la chat ha messaggi o aggiornamenti non letti
     */
    public ChatSummary(String username, boolean unread) {
        this.username = username;
        this.unread = unread;
    }

    /** @return lo username dell'altro utente della chat */
    public String getUsername() {
        return username;
    }

    /** @return {@code true} se la chat ha messaggi o aggiornamenti non letti */
    public boolean isUnread() {
        return unread;
    }
}
