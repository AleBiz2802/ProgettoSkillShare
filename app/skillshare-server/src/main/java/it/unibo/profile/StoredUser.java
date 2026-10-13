package it.unibo.profile;

import java.io.Serializable;

/**Rappresenta un utente lato server.
 * <p>Contiene il profilo pubblico dell'utente e l'hash della password, che non deve essere inviato al client</p>
 */

public class StoredUser implements Serializable {

    private Utente profile;
    private String passwordHash;

    @SuppressWarnings("unused")
    public StoredUser() {

    }

    /**
     * Crea un utente con profilo e hash della password
     *
     * @param profile profilo pubblico dell'utente
     * @param passwordHash hash della password
     */

    public StoredUser(Utente profile, String passwordHash) {
        this.profile = profile;
        this.passwordHash = passwordHash;
    }

    public Utente getProfile() {
        return profile;
    }

    public String getPasswordHash() {
        return passwordHash;
    }


}
