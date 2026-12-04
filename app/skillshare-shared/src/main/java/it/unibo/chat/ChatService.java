package it.unibo.chat;

import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;
import it.unibo.profile.AuthException;

import java.util.Date;
import java.util.List;

/** Servizio RPC per la lettura delle chat dell'utente e lo scambio dei messaggi. */
@RemoteServiceRelativePath("chat")
public interface ChatService extends RemoteService {

    /**
     * Restituisce le chat dell'utente autenticato: una per ogni utente con cui ha almeno una richiesta, in qualunque
     * ruolo.
     * @return le chat, dalla più recente rispetto all'ultimo messaggio o all'ultimo cambio di stato delle richieste,
     * ciascuna con {@link ChatSummary#isUnread()}; <br> lista vuota se l'utente non ha richieste
     * @throws AuthException se l'utente non è autenticato
     */
    List<ChatSummary> getChats() throws AuthException;

    /**
     * Restituisce il contenuto della chat tra l'utente autenticato e un altro utente.
     * @param username username dell'altro utente
     * @return gli annunci e le richieste della coppia, divisi nelle schede <i>Imparo</i> e <i>Insegno</i>
     * @throws AuthException se l'utente non è autenticato
     * @throws ChatException con {@link ChatError#CHAT_NOT_AVAILABLE} se tra i due utenti non c'è nessuna richiesta
     */
    ChatContent getChat(String username) throws AuthException, ChatException;

    /**
     * Invia un messaggio all'altro utente della chat.
     * @param username username del destinatario
     * @param text     testo del messaggio
     * @return il messaggio inviato, con ID e istante di invio assegnati dal server
     * @throws AuthException se l'utente non è autenticato
     * @throws ChatException con {@link ChatError#MESSAGE_EMPTY} se il testo è vuoto o di soli spazi, con
     *                       {@link ChatError#CHAT_NOT_AVAILABLE} se tra i due utenti non c'è nessuna richiesta
     */
    ChatMessage sendMessage(String username, String text) throws AuthException, ChatException;

    /**
     * Attende gli aggiornamenti dell'utente (messaggi nuovi, richieste variate della chat aperta e lo stato di lettura
     * della chat)
     * @param username username dell'altro utente della chat aperta; {@code null} se nessuna chat è aperta e serve solo
     *                 {@link ChatUpdate#isUnread()}
     * @param since    istante dell'ultima lettura, dal {@link ChatUpdate#getSince()} dell'ultima risposta; {@code null}
     *                 alla prima chiamata
     * @return {@link ChatUpdate} se {@code since} è {@code null}: tutti i messaggi della coppia; altrimenti appena l'utente ha un
     * aggiornamento (messaggi, richieste o letture); <br> <b>null</b> se alla scadenza dell'attesa non ce ne sono
     * @throws AuthException se l'utente non è autenticato
     * @throws ChatException con {@link ChatError#CHAT_NOT_AVAILABLE} se tra i due utenti non c'è nessuna richiesta
     */
    ChatUpdate waitForUpdates(String username, Date since) throws AuthException, ChatException;

    /**
     * Segna come letta la chat con un altro utente, all'istante corrente del server.
     * @param username username dell'altro utente
     * @throws AuthException se l'utente non è autenticato
     * @throws ChatException con {@link ChatError#CHAT_NOT_AVAILABLE} se tra i due utenti non c'è nessuna richiesta
     */
    void markRead(String username) throws AuthException, ChatException;
}