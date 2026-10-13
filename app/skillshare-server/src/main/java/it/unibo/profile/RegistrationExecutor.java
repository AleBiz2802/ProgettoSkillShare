package it.unibo.profile;

import it.unibo.DatabaseCore;

import java.util.concurrent.ConcurrentMap;

/**
 * Estende {@link UserAuthRepository} per fornire la scrittura alla collezione di utenti.
 */

public class RegistrationExecutor extends UserAuthRepository {
    /**
     * Salva un nuovo utente se l'email non è già presente.
     *
     * @param utente utente da salvare
     * @return <b>true</b> se l'utente è stato salvato, <br> <b>false</b> se l'email è già presente, è vuota o se i dati sono {@code null}
     * @implNote L'email viene normalizzata; l'inserimento è atomico.
     */
    public boolean salva(StoredUser utente) {
        if (utente == null || utente.getProfile() == null || utente.getProfile().getEmail() == null)
            return false;

        String emailNormalizzata = normalizzaEmail(utente.getProfile().getEmail());
        if (emailNormalizzata.isEmpty()) return false;

        ConcurrentMap<String, StoredUser> utenti = users();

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
}