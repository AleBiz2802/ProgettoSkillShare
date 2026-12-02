package it.unibo.chat;

import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;
import it.unibo.profile.AuthException;

import java.util.List;

/** Servizio RPC per la lettura delle chat dell'utente. */
@RemoteServiceRelativePath("chat")
public interface ChatService extends RemoteService {

    /**
     * Restituisce le chat dell'utente autenticato: una per ogni utente con cui ha almeno una richiesta, in qualunque
     * ruolo.
     * @return le chat, dalla più recente rispetto all'ultimo cambio di stato delle richieste di ciascuna; <br> lista
     * vuota se l'utente non ha richieste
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
}
