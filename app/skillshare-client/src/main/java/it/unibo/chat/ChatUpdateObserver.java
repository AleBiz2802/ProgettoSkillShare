package it.unibo.chat;

/** Ascolta gli aggiornamenti dell'utente (messaggi e letture delle chat), ricevuti da {@link ChatUpdates}. */
@FunctionalInterface
public interface ChatUpdateObserver {

    /**
     * Avvisa che il server ha risposto con degli aggiornamenti.
     * @param update i messaggi nuovi della chat aperta, in ordine di invio  e se c'è una chat non letta
     */
    void onUpdate(ChatUpdate update);
}
