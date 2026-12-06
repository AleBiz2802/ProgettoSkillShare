package it.unibo.chat;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.Timer;
import it.unibo.AppCallback;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Subject dell'<i>Observer</i> degli aggiornamenti dell'utente (chat aperta e chat non lette), con istanza unica nel
 * client.
 * <p>
 * Finché ha almeno un osservatore tiene aperta una chiamata {@link ChatService#waitForUpdates(String, Date)}, anche
 * senza chat aperta: alla risposta avvisa gli osservatori e richiama con l'istante ricevuto. Se la chiamata fallisce
 * richiama dopo {@value #RETRY_MILLIS} millisecondi; senza osservatori non richiama.
 * </p>
 */
public final class ChatUpdates {
    public static final ChatUpdates INSTANCE = new ChatUpdates();
    private static final int RETRY_MILLIS = 5000;
    private final ChatServiceAsync service = GWT.create(ChatService.class);
    private final List<ChatUpdateObserver> observers = new ArrayList<>();

    private final Timer retry = new Timer() {
        @Override
        public void run() {
            requestUpdates();
        }
    };
    /** Username dell'altro utente della chat aperta; {@code null} se nessuna è aperta */
    private String partner;
    private Date lastReadAt;
    private int callNumber;

    private ChatUpdates() {
    }

    /**
     * Registra un osservatore; se è il primo avvia la chiamata, con {@code since} {@code null}.
     * @param observer l'osservatore da avvisare a ogni risposta
     */
    public void attach(ChatUpdateObserver observer) {
        if (observers.contains(observer)) {
            return;
        }
        observers.add(observer);

        if (observers.size() == 1) {
            lastReadAt = null;
            requestUpdates();
        }
    }

    /**
     * Scollega un osservatore
     * @param observer l'osservatore registrato
     */
    public void detach(ChatUpdateObserver observer) {
        if (observers.remove(observer) && observers.isEmpty()) {
            ++callNumber;
            retry.cancel(); // se non ne restano annulla la chiamata
        }
    }

    /**
     * Apre una chat: le risposte riguardano questa, a partire da tutti i suoi messaggi.
     * <p>Con almeno un osservatore apre subito una nuova chiamata e ignora la risposta della precedente.</p>
     * @param username username dell'altro utente della chat; {@code null} quando nessuna chat è aperta: le risposte
     *                 non hanno messaggi e riguardano solo le chat non lette
     */
    public void setOpenChat(String username) {
        partner = username;
        lastReadAt = null;
        requestUpdates();
    }

    /** Apre una chiamata per la chat aperta (o per le sole chat non lette), se c'è almeno un osservatore; annulla la precedente. */
    private void requestUpdates() {
        retry.cancel();
        int thisCall = ++callNumber;
        if (observers.isEmpty()) {
            return;
        }
        service.waitForUpdates(partner, lastReadAt, new AppCallback<>() {
            @Override
            public void onSuccess(ChatUpdate update) {
                if (thisCall != callNumber || isOutdated()) {
                    return;
                }
                if (update != null) {
                    lastReadAt = update.getSince();
                    for (ChatUpdateObserver observer : new ArrayList<>(observers)) {
                        observer.onUpdate(update);
                    }
                }
                if (thisCall == callNumber) {
                    requestUpdates();
                }
            }

            @Override
            protected void onError(Throwable caught) {
                if (thisCall == callNumber) {
                    retry.schedule(RETRY_MILLIS);
                }
            }
        });
    }
}
