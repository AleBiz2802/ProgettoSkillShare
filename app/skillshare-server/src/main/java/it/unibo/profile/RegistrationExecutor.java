package it.unibo.profile;

import it.unibo.DatabaseCore;

import java.util.concurrent.ConcurrentMap;

/**
 * Estende {@link UserAuthRepository} per fornire la scrittura alla collezione di utenti.
 */

public class RegistrationExecutor extends UserAuthRepository {


    /**
     * Verifica se lo username è già utilizzato
     * da un altro utente.
     *
     * @param username username da verificare
     * @return true se lo username esiste già
     */
    public boolean usernameExists(String username) {

        if (username == null) {
            return false;
        }

        String name = username.trim();

        for (StoredUser storedUser : users().values()) {

            if (storedUser == null || storedUser.getProfile() == null) {
                continue;
            }

            String storedUsername = storedUser.getProfile().getUsername();

            if (storedUsername != null && storedUsername.trim().equalsIgnoreCase(name)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Salva un nuovo utente se l'email non è già presente.
     *
     * @param storedUser utente da salvare
     * @return <b>true</b> se l'utente è stato salvato, <br> <b>false</b> se l'email è già presente, è vuota o se i dati sono {@code null}
     * @implNote L'email viene normalizzata; l'inserimento è atomico.
     */
    public boolean save(StoredUser storedUser) {
        if (storedUser == null || storedUser.getProfile() == null || storedUser.getProfile().getEmail() == null) {
            return false;
        }

        String normalizedEmail = normalizeEmail(storedUser.getProfile().getEmail());
        if (normalizedEmail.isEmpty()) return false;

        // Prepara i dati prima della transazione
        User normalizedProfile = new User(normalizedEmail);
        normalizedProfile.setUsername(storedUser.getProfile().getUsername());
        normalizedProfile.setBio(storedUser.getProfile().getBio());
        normalizedProfile.setPhoto(storedUser.getProfile().getPhoto());

        StoredUser normalizedStoredUser = new StoredUser(normalizedProfile, storedUser.getPasswordHash());

        return DatabaseCore.callInTransaction(() -> {
            ConcurrentMap<String, StoredUser> storedUsers = users();

            StoredUser existing = storedUsers.putIfAbsent(normalizedEmail, normalizedStoredUser);

            return existing == null;
        });
    }
}
