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
     * @return le chat, dalla più recente rispetto all'ultimo messaggio o all'ultimo cambio di stato delle richieste;
     * <br> lista vuota se l'utente non ha richieste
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
     * Attende i messaggi nuovi della chat con un altro utente.
     * @param sender username dell'altro utente
     * @param since    istante dell'ultima lettura, dal {@link ChatUpdate#getSince()} dell'ultima risposta;
     *                 {@code null} alla prima chiamata
     * @return con {@code since} {@code null}, subito, tutti i messaggi della coppia; <br> altrimenti i messaggi non
     * precedenti a {@code since}, appena ce ne sono; {@code null} se alla scadenza dell'attesa non ce ne sono
     * @throws AuthException se l'utente non è autenticato
     * @throws ChatException con {@link ChatError#CHAT_NOT_AVAILABLE} se tra i due utenti non c'è nessuna richiesta
     */
    ChatUpdate waitForUpdates(String sender, Date since) throws AuthException, ChatException;
}
