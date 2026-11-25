package it.unibo.error;

/** Errore che porta il messaggio da mostrare all'utente. */
public interface ErrorWithMessage {
    /** @return il messaggio da mostrare all'utente */
    String getMessage();
}
