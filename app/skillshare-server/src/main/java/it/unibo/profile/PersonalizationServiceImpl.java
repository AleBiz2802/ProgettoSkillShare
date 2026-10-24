package it.unibo.profile;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

public class PersonalizationServiceImpl extends RemoteServiceServlet implements PersonalizationService{
    private static final String SESSION_USER_KEY = "user";
    private final PersonalizationManager personalizationManager;



    public PersonalizationServiceImpl() {
        UserAuthRepository repository = new UserAuthRepository();
        this.personalizationManager = new PersonalizationManager(new PersonalizationExecutor(repository));
    }

    /** The constructor for dependency injection */
    PersonalizationServiceImpl(PersonalizationManager personalizationManager) {
    this.personalizationManager = personalizationManager;
}

     /**{@inheritDoc}
     */
    @Override
    public boolean aggiornaUtente(Utente user) {
        HttpServletRequest servletRequest = getThreadLocalRequest();
        HttpSession session = servletRequest.getSession(false);
        if(user==null || session == null) return false; //Se non trova l'utente della sessione attiva non esegue
        Utente loggedUser = (Utente) session.getAttribute(SESSION_USER_KEY);
        if (loggedUser == null) { return false; }
        return personalizationManager.aggiornaUtente(loggedUser,user);
    }

    /**{@inheritDoc}
     */
    @Override
    public boolean aggiornaDatiProfilo(Utente user){
        HttpServletRequest servletRequest = getThreadLocalRequest();
        HttpSession session = servletRequest.getSession(false);
        if(user==null || session == null) return false; //Se non trova l'utente della sessione attiva non esegue
        Utente loggedUser = (Utente) session.getAttribute(SESSION_USER_KEY);
        if (loggedUser == null) { return false; }
        boolean success =  personalizationManager.aggiornaDatiProfilo(loggedUser,user);

        // Sincronizza la sessione con le modifiche
        if (success) {
            loggedUser.setEmail(user.getEmail());
            loggedUser.setBio(user.getBio());
            loggedUser.replaceCompetenze(user.getCompetenze());

            session.setAttribute(
                SESSION_USER_KEY, loggedUser
            );
        }

        return success;
            
    }

    


    
}
