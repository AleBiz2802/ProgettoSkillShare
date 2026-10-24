package it.unibo.profile;

import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;

@RemoteServiceRelativePath("profile")
public interface PersonalizationService extends RemoteService{
    /** Aggiorna l'utente.
     * @param user Utente a cui verranno fatto le modifiche
     * @return se le modifiche vengono eseguite o no
     */
    boolean aggiornaUtente(Utente user);

    boolean aggiornaDatiProfilo(Utente user);

    
}
