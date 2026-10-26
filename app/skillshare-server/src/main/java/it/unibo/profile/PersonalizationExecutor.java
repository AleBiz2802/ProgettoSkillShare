package it.unibo.profile;


public class PersonalizationExecutor {

 private final UserAuthRepository repository;

 public PersonalizationExecutor(UserAuthRepository repository) {
        this.repository = repository;
    }

    /**
     * Aggiorna l'istanza dell'utente con i campi personalizzabili
     * @param email email dell'utente corrente
     * @param updatedUser rappresentazione dell'utente con campi personalizzati aggiornati
     * @return La risposta del repository
     */
    public boolean aggiornaUtente(String email, Utente updatedUser){
        
        return repository.aggiornaUtente(email,updatedUser);
    }

    public boolean aggiornaDatiProfilo(String email, Utente updatedUser){
        return repository.aggiornaDatiProfilo(email,updatedUser);
    }
    
}
