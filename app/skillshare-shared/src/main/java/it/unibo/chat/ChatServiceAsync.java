package it.unibo.chat;

import com.google.gwt.user.client.rpc.AsyncCallback;

import java.util.List;

/** Interfaccia asincrona del servizio RPC per la lettura delle chat. */
public interface ChatServiceAsync {

    /**
     * Richiede al server le chat dell'utente.
     * @see ChatService#getChats()
     */
    void getChats(AsyncCallback<List<ChatSummary>> callback);

    /**
     * Richiede al server il contenuto della chat con un altro utente.
     * @see ChatService#getChat(String)
     */
    void getChat(String username, AsyncCallback<ChatContent> callback);
}
