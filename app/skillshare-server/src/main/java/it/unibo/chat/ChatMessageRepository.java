package it.unibo.chat;

import it.unibo.database.DatabaseCore;
import it.unibo.database.SortedCollectionName;

import java.util.*;
import java.util.concurrent.ConcurrentNavigableMap;

/**
 * Repository dei messaggi delle chat su MapDB.
 * <p>
 * I messaggi sono rappresentati in una collezione ordinata ({@link SortedCollectionName}), con chiave la tupla
 * {@code (utenteA, utenteB, istante, id)}. I due utenti sono in ordine alfabetico, quindi la chiave è la stessa per i
 * due versi della chat; le tuple si ordinano campo per campo, quindi i messaggi di una coppia sono in ordine di invio:
 * per istante e, a pari istante, per id.
 * </p>
 * @implNote
 */
public class ChatMessageRepository {
    /** @return i due username in ordine lessicografico */
    private static String[] orderedPair(String userA, String userB) {
        return userA.compareTo(userB) < 0 ? new String[] {userA, userB} : new String[] {userB, userA};
    }

    /** @return la chiave della collezione per il messaggio */
    private static Object[] key(ChatMessage message) {
        String[] pair = orderedPair(message.getSenderUsername(), message.getRecipientUsername());
        return new Object[] {pair[0], pair[1], message.getSentAt().getTime(), message.getId()};
    }

    /** @return la collezione dei messaggi, ordinata per chiave. */
    private ConcurrentNavigableMap<Object[],ChatMessage> messages() {
        return DatabaseCore.sortedCollection(SortedCollectionName.CHAT_MESSAGES);
    }

    /**
     * @param fromInstant istante da cui prendere i messaggi, estremo compreso; {@code null} per tutti i messaggi
     * @return i messaggi della coppia, in ordine di invio, dall'istante indicato in poi
     */
    private Collection<ChatMessage> messagesOfPair(String userA, String userB, Long fromInstant) {
        String[] pair = orderedPair(userA, userB);
        Object[] from = fromInstant == null ? new Object[] {pair[0], pair[1]} : new Object[] {pair[0], pair[1], fromInstant};
        // se le chiavi hanno {pair[0], pair[1], fromInstant} con stesso fromIstant comprende anche quelli con id minore (chiave troncata)
        return messages().subMap(from, true, new Object[] {pair[0], pair[1], null}, true).values();
    }   //                                                            {a, b, null} starebbe a dire (a, b, +∞) ovvero tutti i messaggi di a, b con qualsiasi istante

    /**
     * Salva un nuovo messaggio senza sovrascriverne uno esistente.
     * @throws IllegalArgumentException se il messaggio, il suo id, il mittente, il destinatario o l'istante di invio
     *                                  mancano, o se esiste già un messaggio con la stessa chiave
     */
    public void saveMessage(ChatMessage message) {
        if (message == null || message.getId() == null || message.getId()
                .isBlank() || message.getSenderUsername() == null || message.getRecipientUsername() == null || message.getSentAt() == null) {
            throw new IllegalArgumentException("Il messaggio, il suo id, il mittente, il destinatario e l'istante di invio sono obbligatori");
        }
        if (messages().putIfAbsent(key(message), message) != null) {
            throw new IllegalArgumentException("Il messaggio esiste già");
        }
    }

    /**
     * @return i messaggi scambiati tra i due utenti, in ordine di invio, in qualunque verso; lista vuota se uno dei due
     * username è {@code null}
     */
    public List<ChatMessage> findMessagesBetween(String userA, String userB) {
        return findMessagesSince(userA, userB, null);
    }

    /**
     * @param since istante da cui includere i messaggi, estremo compreso; {@code null} per tutti
     * @return i messaggi scambiati tra i due utenti inviati da {@code since} in poi, in ordine di invio (a pari
     * istante, per id), in qualunque verso; lista vuota se uno dei due username è {@code null}
     */
    public List<ChatMessage> findMessagesSince(String userA, String userB, Date since) {
        if (userA == null || userB == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(messagesOfPair(userA, userB, since == null ? null : since.getTime()));
    }

    /**
     * @return l'ultimo messaggio scambiato tra i due utenti, in qualunque verso; {@code null} se non ce ne sono o se
     * uno dei due username è {@code null}
     * @implNote A pari istante vale l'id maggiore
     */
    public ChatMessage findLastMessageBetween(String userA, String userB) {
        if (userA == null || userB == null) {
            return null;
        }
        String[] pair = orderedPair(userA, userB);
        Map.Entry<Object[],ChatMessage> last = messages().lowerEntry(new Object[] {pair[0], pair[1], null});

        if (last == null || !pair[0].equals(last.getKey()[0]) || !pair[1].equals(last.getKey()[1])) {
            return null;    // sono i casi in cui non ci sono messaggi tra i due utenti e quindi restituirebbe l'entry di un'altra coppia
        }
        return last.getValue();
    }

    /**
     * Verifica se un utente ha scritto a un altro dopo un istante.
     * @param sender    username del mittente
     * @param recipient username del destinatario
     * @param after     istante, estremo escluso
     * @return {@code true} se {@code sender} ha inviato a {@code recipient} almeno un messaggio con istante successivo
     * a {@code after}; {@code false} se non ce ne sono o se un argomento è {@code null}
     */
    public boolean hasMessageSentAfter(String sender, String recipient, Date after) {
        if (sender == null || recipient == null || after == null) {
            return false;
        }
        return messagesOfPair(sender, recipient, after.getTime() + 1).stream()
                .anyMatch(message -> sender.equals(message.getSenderUsername()));
    }
}
