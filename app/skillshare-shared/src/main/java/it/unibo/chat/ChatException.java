package it.unibo.chat;

/**
 * Eccezione lanciata quando una chat non può essere caricata.
 * <p>Il motivo è un valore di {@link ChatError}.</p>
 */
public class ChatException extends Exception {
    private ChatError error;

    /** Costruttore necessario per la serializzazione GWT-RPC. */
    @SuppressWarnings("unused")
    private ChatException() {
    }

    public ChatException(ChatError error) {
        super(error.getMessage());
        this.error = error;
    }

    public ChatError getError() {
        return error;
    }
}
