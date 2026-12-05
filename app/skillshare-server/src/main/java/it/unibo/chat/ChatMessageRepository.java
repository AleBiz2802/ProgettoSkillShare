package it.unibo.chat;

import it.unibo.database.CollectionName;
import it.unibo.database.DatabaseCore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

/** Repository dei messaggi delle chat su MapDB. */
public class ChatMessageRepository {
    /** Ordine di invio: per istante e, a pari istante, per id */
    private static final Comparator<ChatMessage> SENDING_ORDER = Comparator.comparing(ChatMessage::getSentAt).thenComparing(ChatMessage::getId);

    private static boolean isBetween(ChatMessage message, String userA, String userB) {
        return (userA.equals(message.getSenderUsername()) && userB.equals(message.getRecipientUsername()))
                || (userB.equals(message.getSenderUsername()) && userA.equals(message.getRecipientUsername()));
    }

    /** @return la collezione dei messaggi, indicizzata per id. */
    private ConcurrentMap<String,ChatMessage> messages() {
        return DatabaseCore.collection(CollectionName.CHAT_MESSAGES);
    }

    /**
     * Salva un nuovo messaggio senza sovrascriverne uno esistente.
     * @throws IllegalArgumentException se il messaggio o il suo id mancano, o se esiste già un messaggio con quell'id
     */
    public void saveMessage(ChatMessage message) {
        if (message == null || message.getId() == null || message.getId().isBlank()) {
            throw new IllegalArgumentException("Il messaggio e il suo id sono obbligatori");
        }
        if (messages().putIfAbsent(message.getId(), message) != null) {
            throw new IllegalArgumentException("Il messaggio esiste già");
        }
    }

    /**
     * @return i messaggi scambiati tra i due utenti, in ordine di invio, in qualunque verso; lista vuota se uno dei due
     * username è {@code null}
     */
    public List<ChatMessage> findMessagesBetween(String userA, String userB) {
        if (userA == null || userB == null) {
            return new ArrayList<>();
        }
        return messages().values()
                .stream()
                .filter(message -> isBetween(message, userA, userB))
                .sorted(SENDING_ORDER)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * @return l'ultimo messaggio scambiato tra i due utenti, in qualunque verso; {@code null} se non ce ne sono o se uno
     * dei due username è {@code null}
     */
    public ChatMessage findLastMessageBetween(String userA, String userB) {
        if (userA == null || userB == null) {
            return null;
        }
        return messages().values()
                .stream()
                .filter(message -> isBetween(message, userA, userB))
                .max(SENDING_ORDER)
                .orElse(null);
    }
}
