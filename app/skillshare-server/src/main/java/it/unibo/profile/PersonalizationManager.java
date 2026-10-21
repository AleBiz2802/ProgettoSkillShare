package it.unibo.profile;

public class PersonalizationManager {
     private final PersonalizationExecutor executor;

     public PersonalizationManager(PersonalizationExecutor executor) {
        this.executor = executor;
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
}
