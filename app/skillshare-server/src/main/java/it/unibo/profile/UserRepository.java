package it.unibo.profile;

import it.unibo.database.CollectionName;
import it.unibo.database.DatabaseCore;
import it.unibo.skill.Tag;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentMap;

/**
 * Repository degli utenti su MapDB: legge e scrive la collezione {@code users} e normalizza le email.
 * @implNote Le scritture non aprono transazioni né fanno commit: se ne occupa il manager con
 * {@link it.unibo.database.TransactionRunner}.
 * @see AuthenticationInterface
 */
public class UserRepository implements AuthenticationInterface {
    /**
     * Restituisce la collezione degli utenti, indicizzata per email normalizzata.
     * @return la collezione degli utenti
     * @implNote Il DB viene richiesto a {@link DatabaseCore} a ogni chiamata.
     * @implSpec L'accesso diretto alla collezione non è consentito fuori dal package. <br> Vi si accede con metodi
     * pubblici dedicati
     */
    protected ConcurrentMap<String,StoredUser> users() {
        return DatabaseCore.collection(CollectionName.USERS);
    }

    /**
     * Normalizza un'email rimuovendo spazi e convertendo in minuscolo.
     * @param email email da normalizzare
     * @return <b>email</b> normalizzata oppure <br><b>null</b> se l'input è null
     */
    private String normalizeEmail(String email) {
        if (email == null) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** {@inheritDoc} */
    public StoredUser findByEmail(String email) {
        String normalizedEmail = normalizeEmail(email);
        if (normalizedEmail == null || normalizedEmail.isEmpty()) {
            return null;
        }
        return users().get(normalizedEmail);
    }

    /**
     * Restituisce il profilo dell'utente con l'email indicata.
     * @param email email dell'utente
     * @return <b>profilo</b> dell'utente <br> <b>null</b> se l'email è null o l'utente non esiste
     */
    public User getProfile(String email) {
        StoredUser storedUser = findByEmail(email);
        return storedUser == null ? null : storedUser.getProfile();
    }

    /** {@inheritDoc} */
    @Override
    public User requireProfile(String email) throws AuthException {
        User profile = getProfile(email);
        if (profile == null) {
            throw new AuthException(AuthError.NOT_AUTHENTICATED);
        }
        return profile;
    }

    /**
     * Verifica se lo username è già utilizzato da un altro utente.
     * @param username username da verificare
     * @return <b>true</b> se lo username esiste già <br> <b>false</b> altrimenti
     */
    public boolean usernameExists(String username) {
        if (username == null) {
            return false;
        }
        String name = username.trim();
        for (StoredUser u : users().values()) {
            if (u == null || u.getProfile() == null || u.getProfile().getUsername() == null) {
                continue;
            }
            if (u.getProfile().getUsername().trim().equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Salva un nuovo utente se l'email non è già presente.
     * @param storedUser utente da salvare
     * @return <b>true</b> se l'utente è stato salvato, <br> <b>false</b> se l'email è già presente, è vuota o se i dati
     * sono {@code null}
     * @implNote L'email viene normalizzata; l'inserimento è atomico.
     */
    public boolean save(StoredUser storedUser) {
        if (storedUser == null || storedUser.getProfile() == null || storedUser.getProfile().getEmail() == null) {
            return false;
        }
        String normalizedEmail = normalizeEmail(storedUser.getProfile().getEmail());
        if (normalizedEmail.isEmpty()) {
            return false;
        }
        // Prepara i dati prima della transazione
        User normalizedProfile = new User(normalizedEmail);
        normalizedProfile.setUsername(storedUser.getProfile().getUsername());
        normalizedProfile.setBio(storedUser.getProfile().getBio());
        normalizedProfile.setPhoto(storedUser.getProfile().getPhoto());

        StoredUser normalizedStoredUser = new StoredUser(normalizedProfile, storedUser.getPasswordHash());
        return users().putIfAbsent(normalizedEmail, normalizedStoredUser) == null;
    }

    /**
     * Aggiorna biografia e tag del profilo dell'utente. L'email dell'utente non viene modificata.
     * @param email email dell'utente
     * @param bio   nuova biografia
     * @param tags  nuovi tag del profilo
     * @return il profilo aggiornato, oppure null se l'utente non esiste
     */
    public User updateProfile(String email, String bio, List<Tag> tags) {
        StoredUser storedUser = findByEmail(email);

        if (storedUser == null || storedUser.getProfile() == null) {
            return null;
        }

        User profile = storedUser.getProfile();
        profile.setBio(bio);
        profile.replaceTag(tags);

        users().put(normalizeEmail(email), storedUser);
        return profile;
    }

    /**
     * Aggiorna la foto del profilo dell'utente.
     * @param email    email dell'utente
     * @param fileName nome del nuovo file
     * @return il nome della foto precedente, oppure null se non presente
     */
    public String setPhoto(String email, String fileName) {
        StoredUser storedUser = findByEmail(email);
        if (storedUser == null || storedUser.getProfile() == null) {
            return null;
        }
        User profile = storedUser.getProfile();
        String oldPhoto = profile.getPhoto();
        profile.setPhoto(fileName);

        users().put(normalizeEmail(email), storedUser);
        return oldPhoto;
    }

    /**
     * Rimuove la foto del profilo dell'utente.
     * @param email email dell'utente
     * @return il nome della foto precendente, oppure null se non presente
     */
    public String removePhoto(String email) {
        StoredUser storedUser = findByEmail(email);
        if (storedUser == null || storedUser.getProfile() == null) {
            return null;
        }
        User profile = storedUser.getProfile();
        String oldPhoto = profile.getPhoto();
        profile.setPhoto(null);

        users().put(normalizeEmail(email), storedUser);
        return oldPhoto;
    }

    /** {@inheritDoc} */
    public void updateFirstAccess(String email, boolean firstAccess) throws AuthException {
        StoredUser rawUser = findByEmail(email);

        if (rawUser == null) {
            throw new AuthException(AuthError.NOT_AUTHENTICATED);
        }
        rawUser.getProfile().setFirstAccess(firstAccess);
        users().put(normalizeEmail(email), rawUser);
    }

    /** {@inheritDoc} */
    @Override
    public User findByUsername(String username) {
        if (username == null) {
            return null;
        }
        String name = username.trim();
        for (StoredUser u : users().values()) {
            if (u == null || u.getProfile() == null || u.getProfile().getUsername() == null) {
                continue;
            }
            if (u.getProfile().getUsername().trim().equalsIgnoreCase(name)) {
                return u.getProfile();
            }
        }
        return null;
    }
}
