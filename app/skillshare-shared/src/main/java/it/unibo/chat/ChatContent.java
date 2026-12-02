package it.unibo.chat;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Contenuto della chat con un altro utente, diviso nelle schede <i>Imparo</i> e <i>Insegno</i> */
public class ChatContent implements Serializable {
    /** Username dell'altro utente della chat. */
    private String username;
    /** Scheda <i>Imparo</i>: gli annunci dell'altro utente, per le richieste in cui l'utente è studente. */
    private List<AdvertRequests> learning = new ArrayList<>();
    /** Scheda <i>Insegno</i>: gli annunci dell'utente, per le richieste in cui l'utente è insegnante. */
    private List<AdvertRequests> teaching = new ArrayList<>();

    /** Costruttore necessario per la serializzazione GWT-RPC. */
    public ChatContent() {
    }

    /**
     * @param username username dell'altro utente
     * @param learning voci della scheda <i>Imparo</i>
     * @param teaching voci della scheda <i>Insegno</i>
     */
    public ChatContent(String username, List<AdvertRequests> learning, List<AdvertRequests> teaching) {
        this.username = username;
        this.learning = new ArrayList<>(learning);
        this.teaching = new ArrayList<>(teaching);
    }

    /** @return lo username dell'altro utente della chat */
    public String getUsername() {
        return username;
    }

    /** @return le voci della scheda <i>Imparo</i> */
    public List<AdvertRequests> getLearning() {
        return learning;
    }

    /** @return le voci della scheda <i>Insegno</i> */
    public List<AdvertRequests> getTeaching() {
        return teaching;
    }
}
