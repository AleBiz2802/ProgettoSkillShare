package it.unibo.chat;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * È il <i>Subject</i> dell'<i>Observer</i> delle chat: avvisa gli utenti delle variazioni.
 * <p>
 * Chi attende si registra con {@link #attach(String, Runnable)}; chi modifica messaggi o richieste chiama
 * {@link #notifyUsers(String...)} dopo il commit.
 * </p>
 * @implNote L'istanza unica {@link #INSTANCE} è condivisa dalle servlet, che la passano ai manager
 */
public class ChatEvents {
    public static final ChatEvents INSTANCE = new ChatEvents();
    /** Listener di ogni utente, per username */
    private final ConcurrentMap<String,Set<Runnable>> listeners = new ConcurrentHashMap<>();

    ChatEvents() {
    }

    /**
     * Registra un listener agli aggiornamenti di un utente.
     * @param username username dell'utente
     * @param listener eseguito a ogni {@link #notifyUsers(String...)} che include l'utente
     */
    public void attach(String username, Runnable listener) {
        listeners.compute(username, (listenedUser, attached) -> {
            Set<Runnable> updated = attached == null ? new CopyOnWriteArraySet<>() : attached;
            updated.add(listener);
            return updated;
        });
    }

    /**
     * Ritira un listener dagli aggiornamenti di un utente.
     * @param username username dell'utente
     * @param listener il listener registrato; non registrato: nessun effetto
     */
    public void detach(String username, Runnable listener) {
        listeners.computeIfPresent(username, (listenedUser, attached) -> {
            attached.remove(listener);
            return attached.isEmpty() ? null : attached; // nuovo valore associata a username nella ConcurrentMap<String,Set<Runnable>> listeners
        });
    }

    /**
     * Esegue i listener degli utenti indicati.
     * @param usernames username degli utenti da avvisare
     * @implNote Un listener registrato per più degli utenti indicati si esegue una volta sola.
     */
    public void notifyUsers(String... usernames) {
        Set<Runnable> toRun = new LinkedHashSet<>();
        for (String username : usernames) {
            Set<Runnable> attached = username == null ? null : listeners.get(username);
            if (attached != null) {
                toRun.addAll(attached);
            }
        }
        toRun.forEach(Runnable::run); // Notifica ogni listener
    }
}
