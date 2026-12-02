package it.unibo.chat;

import java.io.Serializable;

/** Voce dell'elenco delle chat dell'utente: identifica la chat con l'altro utente. */
public class ChatSummary implements Serializable {
    /** Username dell'altro utente della chat. */
    private String username;

    public ChatSummary() {
    }

    /** @param username username dell'altro utente della chat */
    public ChatSummary(String username) {
        this.username = username;
    }

    /** @return lo username dell'altro utente della chat */
    public String getUsername() {
        return username;
    }
}
