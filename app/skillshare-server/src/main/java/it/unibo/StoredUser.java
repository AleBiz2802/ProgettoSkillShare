package it.unibo;

import java.io.Serializable;

/**
 *
 * Rappresenta un utente lato server.
 *
 * Contiene il profilo pubblico dell'utente e l'hash
 * della password, che non deve essere inviato al client
 */

public class StoredUser implements Serializable {

    private Utente profilo;
    private String passwordHash;

    /** Costruttore vuoto necessario per la serializzazione */
    public StoredUser() {

    }

    /**
     * Crea un utente con profilo e hash della password
     *
     * @param profilo profilo pubblico dell'utente
     * @param passwordHash hash della password
     */

    public StoredUser(Utente profilo, String passwordHash) {
        this.profilo = profilo;
        this.passwordHash = passwordHash;
    }

    public Utente getProfilo() {
        return profilo;
    }

    public String getPasswordHash() {
        return passwordHash;
    }


}
