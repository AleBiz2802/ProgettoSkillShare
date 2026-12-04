package it.unibo.chat;

import it.unibo.error.ErrorWithMessage;

/** Motivi per cui un'operazione sulla chat non riesce. */
public enum ChatError implements ErrorWithMessage {
    CHAT_NOT_AVAILABLE("La chat non è disponibile"),
    MESSAGE_EMPTY("Il messaggio è vuoto");

    private final String message;

    ChatError(String message) {
        this.message = message;
    }

    @Override
    public String getMessage() {
        return message;
    }
}
