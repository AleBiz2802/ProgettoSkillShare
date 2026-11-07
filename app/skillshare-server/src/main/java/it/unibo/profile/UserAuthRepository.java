package it.unibo.profile;

import it.unibo.DatabaseCore;
import it.unibo.skill.Tag;

import org.mapdb.Serializer;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentMap;

/**Repository degli utenti su MapDB: legge la collezione {@code utenti} e normalizza le email.
 * <p>La scrittura è fornita dalla sottoclasse {@link RegistrationExecutor}.</p>
 * @see AuthenticationInterface
 */
public class UserAuthRepository extends Repository implements AuthenticationInterface{
    /**Restituisce la collezione degli utenti, indicizzata per email normalizzata.
     * <p> Il DB viene richiesto a {@link DatabaseCore} a ogni chiamata. </p>
     * @return la collezione degli utenti
     * @implSpec L'accesso diretto alla collezione non è consentito fuori dal package. Vi si accede con metodi pubblici dedicati
     */
    protected ConcurrentMap<String, StoredUser> users() {
        return DatabaseCore.getDB()
                .hashMap("utenti", Serializer.STRING, Serializer.JAVA)
                .createOrOpen();
    }
    /**Normalizza un'email rimuovendo spazi e convertendo in minuscolo.
     * @param email email da normalizzare
     * @return <b>email</b> normalizzata oppure <br><b>null</b> se l'input è null
     */
    @Override
    protected String normalizzaEmail(String email) {
        if (email == null) return null;
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /**{@inheritDoc}*/
    public StoredUser trovaPerEmail(String email) {
        String emailNormalizzata = normalizzaEmail(email);
        if (emailNormalizzata == null || emailNormalizzata.isEmpty())
            return null;
        return users().get(emailNormalizzata);
    }

    /**Restituisce il profilo dell'utente con l'email indicata.
     * @param email email dell'utente
     * @return <b>profilo</b> dell'utente <br> <b>null</b> se l'email è null o l'utente non esiste
     */
    public Utente getProfile(String email) {
        StoredUser storedUser = trovaPerEmail(email);
        return storedUser == null ? null : storedUser.getProfile();
    }

    /** Verifica se lo username è già utilizzato da un altro utente.
     * @param username username da verificare
     * @return <b>true</b> se lo username esiste già <br> <b>false</b> altrimenti
     * */
    public boolean usernameEsistente(String username){
        if (username == null) return false;
        String nome = username.trim();
        for (StoredUser u : users().values()) {
            if (u == null || u.getProfile() == null || u.getProfile().getUsername() == null) continue;
            if (u.getProfile().getUsername().trim().equalsIgnoreCase(nome)) return true;
        }
        return false;
    }

    public boolean aggiornaUtente(String email,Utente updatedUser) {
        if (email == null || email.trim().isEmpty() || updatedUser == null) return false;

        StoredUser storedUser = trovaPerEmail(email);
        if (storedUser == null || storedUser.getProfile() == null) return false;

        Utente profile = storedUser.getProfile();
        if (updatedUser.getFoto() != null)
            profile.setFoto(updatedUser.getFoto());
        if (updatedUser.getBio() != null)
            profile.setBio(updatedUser.getBio());

        List<Tag> skills = updatedUser.getTag();
        if (skills != null) {
            for (Tag tag : skills)
                if (tag != null) profile.setTag(tag);
        }
        users().put(normalizzaEmail(email), storedUser);
        DatabaseCore.getDB().commit();
        return true;
    } 
    /**Aggiorna l'utente modificando lo stato del primo accesso.
     * @param email email dell'utente
     * @param primoAccesso lo stato dell'accesso   
     */
    public void aggiornaPrimoAccesso(String email , boolean primoAccesso) throws AuthException{
        StoredUser rawUser = trovaPerEmail(email);
        if (rawUser == null)
            throw new AuthException(AuthError.NOT_AUTHENTICATED);

        rawUser.getProfile().setPrimoAccesso(primoAccesso);
        users().put(normalizzaEmail(email), rawUser);
        DatabaseCore.getDB().commit();
    }
    /** Modifica i dati del profilo
     * @param email email dell'utente
     * @param updatedUser l'oggetto Utente con campi aggiornati
     * @implNote Durente la modifica dell'email, verifica che email non e' utilizzato per un altro utente
     */
    public boolean aggiornaDatiProfilo(String email,Utente updatedUser) {
        if (email == null || updatedUser == null|| updatedUser.getEmail() == null) {
            return false;
        }
        
        String vecchiaEmail = normalizzaEmail(email);
        String nuovaEmail = normalizzaEmail(updatedUser.getEmail());

        if (vecchiaEmail.isEmpty() || nuovaEmail.isEmpty()) {
            return false;
        }
         // Verifica il formato della nuova email
        if (!nuovaEmail.matches(
                "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            return false;
        }

        // Controlla che la nuova email non sia già registrata
        if (!vecchiaEmail.equals(nuovaEmail)&& users().containsKey(nuovaEmail)) {
            return false;
        }
        StoredUser userRaw = trovaPerEmail(email);

        userRaw.getProfile().setEmail(nuovaEmail);

        // Modifica biografia
        if (updatedUser.getBio() != null) {
            userRaw.getProfile().setBio(updatedUser.getBio());
        }

         if (updatedUser.getTag() != null) {
            userRaw.getProfile().replaceTag(updatedUser.getTag());
        }
        if (!vecchiaEmail.equals(nuovaEmail)) {
            users().remove(vecchiaEmail);
        }
        
         // Salva su MapDB
        users().put(normalizzaEmail(nuovaEmail), userRaw);
        DatabaseCore.getDB().commit();

        return true;
    }

}