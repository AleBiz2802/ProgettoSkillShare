package it.unibo.profile;

import it.unibo.DatabaseCore;
import it.unibo.skill.Competenza;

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
        String emailNormalizzata =
                normalizzaEmail(email);

        if (emailNormalizzata == null ||
                emailNormalizzata.isEmpty()) {
            return null;
        }

        return users().get(emailNormalizzata);
    }

    /**{@inheritDoc}*/
    public boolean aggiornaUtente(String email,Utente updatedUser) {
        if (email == null || email.trim().isEmpty() || updatedUser == null) {
        return false;
        }

        StoredUser storedUser = trovaPerEmail(email);
        if (storedUser == null || storedUser.getProfile() == null) {
        return false;
        }
        Utente profile = storedUser.getProfile();
         if (updatedUser.getFoto() != null) {
            profile.setFoto(updatedUser.getFoto());
        }

        if (updatedUser.getBio() != null) {
            profile.setBio(updatedUser.getBio());
        }

        List<Competenza> competenze = updatedUser.getCompetenze();
        if (competenze != null) {
            for (Competenza competenza : competenze) {
                if (competenza != null) {
                    profile.setCompetenza(competenza);
                }
            }
        }
        users().put(normalizzaEmail(email), storedUser);
        DatabaseCore.getDB().commit();
        return true;
    } 
    /**Aggiorna l'utente modificando lo stato deprimo accesso.
     * @param email email dell'utente
     * @param primoAccesso lo stato dell'accesso   
     */
    public void aggiornaPrimoAccesso(String email , boolean primoAccesso){
        StoredUser rawUser = trovaPerEmail(email);

        if (rawUser == null) {
        throw new IllegalArgumentException("Utente non trovato");
    }
    rawUser.getProfile().setPrimoAccesso(false);

    users().put(normalizzaEmail(email), rawUser);
    DatabaseCore.getDB().commit();

    }

}