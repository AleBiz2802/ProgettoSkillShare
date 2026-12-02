package it.unibo.chat;

import it.unibo.error.ErrorWithMessage;

/** Motivi per cui una chat non si carica. */
public enum ChatError implements ErrorWithMessage {
    CHAT_NOT_AVAILABLE("La chat non è disponibile");

    private final String message;

    ChatError(String message) {
        this.message = message;
    }

    @Override
    public String getMessage() {
        return message;
    }
}
