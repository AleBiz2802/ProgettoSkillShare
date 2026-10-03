package it.unibo;

import org.mapdb.DB;
import org.mapdb.Serializer;

import java.util.Locale;
import java.util.concurrent.ConcurrentMap;

/** Repository degli utenti basato su MapDB*/
public class MapDBUserRepository implements UserRepository {


    /**Restituisce la collezione "utenti" dal database attualmente attivo*/
    private ConcurrentMap<String, Utente> utenti() {
        DB db = DatabaseCore.getDB();
        return db.hashMap("utenti", Serializer.STRING, Serializer.JAVA).createOrOpen();
    }


    /**Metodo per normalizzare l' email*/
    private String normalizzaEmail(String email) {
        if (email == null) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** Gestisce il salvataggio di un nuovo utente nel database,
     * assicurandosi che l'email sia presente, normalizzata e non duplicata. */
    @Override
    public boolean salva(Utente utente) {
        if (utente == null || utente.getEmail() == null) {
            return false;
        }

        String emailNormalizzata = normalizzaEmail(utente.getEmail());
        if (emailNormalizzata.isEmpty()) {
            return false;
        }

        ConcurrentMap<String, Utente> utenti = utenti();

        /**Crea il DTO che verrà realmente salvato*/
        Utente utenteNormalizzato = new Utente(emailNormalizzata);
        utenteNormalizzato.setBio(utente.getBio());
        utenteNormalizzato.setFoto(utente.getFoto());

        /**Inserimento atomico per evitare duplicati anche con richieste concorrenti*/
        Utente precedente = utenti.putIfAbsent(emailNormalizzata, utenteNormalizzato);

        if (precedente != null) {
            return false;
        }

        /**Salva la modifica nel database*/
        DatabaseCore.commit();
        return true;
    }

    /** Permette di recuperare un utente tramite email,
    * applicando la stessa normalizzazione usata durante il salvataggio. */
    @Override
    public Utente trovaPerEmail(String email) {
        String emailNormalizzata = normalizzaEmail(email);

        if (emailNormalizzata == null || emailNormalizzata.isEmpty()){
            return null;
        }
        return utenti().get(emailNormalizzata);
    }

}
