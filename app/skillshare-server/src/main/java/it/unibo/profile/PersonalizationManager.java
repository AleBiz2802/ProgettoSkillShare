package it.unibo.profile;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import it.unibo.skill.Tag;

public class PersonalizationManager {
     private final PersonalizationExecutor executor;

     public PersonalizationManager(PersonalizationExecutor executor) {
        this.executor = executor;
    }


    /**
     * Verifica che non esistano competenze con lo stesso nome.
     */
    private boolean competenzeValide(List<Tag> competenze) {

        if (competenze == null) {
            return true;
        }

        Set<String> nomi = new HashSet<>();

        for (Tag c : competenze) {

            if (c == null || c.getName() == null ||
                c.getName().trim().isEmpty()) {
                return false;
            }

            String nome = c.getName().trim()
                .toLowerCase(Locale.ROOT);

            if (!nomi.add(nome)) {
                return false;
            }
        }

        return true;
    }

     /**Aggiorna l'oggetto utente con campi personalizzati.
     * @param loggedUser utente corrente
     * @param updatedUser rappresentazione dell'utente con campi personalizzati aggiornati
     * @return La risposta dell'esecutore
     */
    public boolean aggiornaUtente(Utente loggedUser, Utente updatedUser){
     if (loggedUser == null || updatedUser == null) {
            return false;
        }
        return executor.aggiornaUtente(loggedUser.getEmail(),updatedUser);
    }

    public boolean aggiornaDatiProfilo(Utente loggedUser, Utente updatedUser){
        if (loggedUser == null || updatedUser == null) {
            return false;
        }
        // Controlla i nomi delle competenze
        if (!competenzeValide(updatedUser.getTag())) {
            return false;
        }
        return executor.aggiornaDatiProfilo( loggedUser.getEmail(),updatedUser);

    }
}
