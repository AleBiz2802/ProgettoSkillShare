package it.unibo.profile;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;
import jakarta.servlet.http.HttpServletRequest;

public class PersonalizationServiceImpl extends RemoteServiceServlet implements PersonalizationService{
    private final PersonalizationManager personalizationManager;
    private final UserAuthRepository userRepository;

    public PersonalizationServiceImpl() {
        this.userRepository = new UserAuthRepository();
        this.personalizationManager = new PersonalizationManager(new PersonalizationExecutor(userRepository));
    }

    /** Costruttore per test */
    PersonalizationServiceImpl(PersonalizationManager personalizationManager, UserAuthRepository userRepository) {
        this.personalizationManager = personalizationManager;
        this.userRepository = userRepository;
    }

     /**{@inheritDoc}*/
    @Override
    public boolean aggiornaUtente(Utente user) {
        Utente loggedUser = userRepository.getProfile(UserSession.getEmail(getThreadLocalRequest()));
        if(user == null || loggedUser == null) return false; // Se non trova l'utente della sessione attiva non esegue
        return personalizationManager.aggiornaUtente(loggedUser,user);
    }

    /**{@inheritDoc}
     * @implNote Se l'operazione riesce, l'email nella sessione viene allineata a quella salvata nel repository.
     */
    @Override
    public boolean aggiornaDatiProfilo(Utente user){
        HttpServletRequest servletRequest = getThreadLocalRequest();
        Utente loggedUser = userRepository.getProfile(UserSession.getEmail(servletRequest));
        if(user==null || loggedUser == null) return false; //Se non trova l'utente della sessione attiva non esegue
        boolean success =  personalizationManager.aggiornaDatiProfilo(loggedUser,user);

        // L'email può essere cambiata: la sessione deve puntare al nuovo profilo
        if (success) {
            StoredUser updatedUser = userRepository.trovaPerEmail(user.getEmail());
            UserSession.setEmail(servletRequest.getSession(false), updatedUser.getProfile().getEmail());
        }
        return success;
    }
}
