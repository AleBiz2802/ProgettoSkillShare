package it.unibo.adv;

import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;
import it.unibo.profile.AuthException;

@RemoteServiceRelativePath("auth")
public interface AdvService extends RemoteService {
    /**Registra un nuovo utente.
     *@param Titolo
     *@param Descrizione
     *@param DispOraria
     *@param nomeCompetenza;
     *@param mailUtente;
     *@param CostoPrestazione;
     */
    Advert addNewAdv(String Titolo,
                     String Descrizione,
                     String DispOraria,
                     String nomeCompetenza,
                     String mailUtente,
                     float CostoPrestazione) throws AuthException,IllegalArgumentException;

}