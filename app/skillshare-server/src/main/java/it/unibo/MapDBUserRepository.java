package it.unibo;

import org.mapdb.DB;
import org.mapdb.Serializer;

import java.util.Locale;
import java.util.concurrent.ConcurrentMap;

/** Permette l'accesso alla collezione "utenti"*/
public class MapDBUserRepository implements UserRepository {


    /**restituisce la collezione "utenti" dat database attualmente attivo*/
    private ConcurrentMap<String, Utente> utenti() {
        DB db = DatabaseCore.getDB();
        return db.hashMap("utenti", Serializer.STRING, Serializer.JAVA).createOrOpen();
    }


    /**metodo per normalizzare la mail*/
    private String normalizzaEmail(String email) {
        if (email == null) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /**salva l'utente in caso non fosse già presente del database*/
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

        /**Creiamo il DTO che verrà realmente salvato*/
        Utente utenteNormalizzato = new Utente(emailNormalizzata);
        utenteNormalizzato.setBio(utente.getBio());
        utenteNormalizzato.setFoto(utente.getFoto());


        Utente precedente = utenti.putIfAbsent(emailNormalizzata, utenteNormalizzato);

        if (precedente != null) {
            return false;
        }

        /**dopo tutti i controlli andiamo a fare la commit per il database*/
        DatabaseCore.commit();
        return true;
    }

    /**metodo per cercare un utente tramite mail*/
    @Override
    public Utente trovaPerEmail(String email) {
        String emailNormalizzata = normalizzaEmail(email);

        if (emailNormalizzata == null || emailNormalizzata.isEmpty()){
            return null;
        }
        return utenti().get(emailNormalizzata);
    }

}
