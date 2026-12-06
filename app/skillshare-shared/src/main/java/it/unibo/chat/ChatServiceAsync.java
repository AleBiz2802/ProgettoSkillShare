package it.unibo.chat;

import com.google.gwt.user.client.rpc.AsyncCallback;

import java.util.Date;
import java.util.List;

/** Interfaccia asincrona del servizio RPC per la lettura delle chat e lo scambio dei messaggi. */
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

    /**
     * Invia un messaggio all'altro utente della chat.
     * @see ChatService#sendMessage(String, String)
     */
    void sendMessage(String username, String text, AsyncCallback<ChatMessage> callback);

    /**
     * Attende gli aggiornamenti dell'utente.
     * @see ChatService#waitForUpdates(String, Date)
     */
    void waitForUpdates(String username, Date since, AsyncCallback<ChatUpdate> callback);

    /**
     * Segna come letta la chat con un altro utente.
     * @see ChatService#markRead(String)
     */
    void markRead(String username, AsyncCallback<Void> callback);
}
