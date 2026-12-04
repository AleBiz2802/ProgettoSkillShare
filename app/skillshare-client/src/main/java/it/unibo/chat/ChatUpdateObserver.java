package it.unibo.chat;

/** Ascolta i messaggi nuovi della chat aperta, ricevuti da {@link ChatUpdates}. */
@FunctionalInterface
public interface ChatUpdateObserver {

    /**
     * Avvisa che il server ha risposto con i messaggi nuovi.
     * @param update i messaggi nuovi, in ordine di invio; con la prima chiamata di una chat tutti quelli della coppia
     */
    void onUpdate(ChatUpdate update);
}
