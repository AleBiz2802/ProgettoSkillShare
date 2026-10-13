package it.unibo.profile;

import it.unibo.DatabaseCore;

import java.util.concurrent.ConcurrentMap;

/** Repository degli utenti basato su MapDB.
 */

public class RegistrationExecutor extends UserAuthRepository {
    /**Salva un nuovo utente se l'email non è già presente.
     *
     * @param utente utente da salvare
     * @return true se il salvataggio riesce, false altrimenti
     */
    public boolean salva(StoredUser utente) {
        if (utente == null ||
                utente.getProfile() == null ||
                utente.getProfile().getEmail() == null)
            return false;


        String emailNormalizzata = normalizzaEmail(utente.getProfile().getEmail());
        if (emailNormalizzata.isEmpty()) return false;

        ConcurrentMap<String, StoredUser> utenti = getDb();

        // Crea un profilo con email normalizzata
        Utente profiloNormalizzato = new Utente(emailNormalizzata);
            profiloNormalizzato.setBio(utente.getProfile().getBio());
            profiloNormalizzato.setFoto(utente.getProfile().getFoto());

        // Mantiene l'hash della password solo lato server
        StoredUser utenteNormalizzato = new StoredUser(profiloNormalizzato, utente.getPasswordHash());

        // Inserimento atomico per evitare duplicati
        StoredUser precedente = utenti.putIfAbsent(emailNormalizzata, utenteNormalizzato);

            if (precedente != null) return false;
            DatabaseCore.commit();
            return true;
    }

    /**Cerca un utente tramite email.
     *
     * @param email email da cercare
     * @return utente trovato oppure null
     */
    public StoredUser trovaPerEmail(String email) {
        String emailNormalizzata = normalizzaEmail(email);

        if (emailNormalizzata == null || emailNormalizzata.isEmpty())
            return null;

        return getDb().get(emailNormalizzata);
    }
}