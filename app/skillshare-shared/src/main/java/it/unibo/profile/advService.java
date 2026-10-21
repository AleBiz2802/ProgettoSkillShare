package it.unibo.profile;

import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;

@RemoteServiceRelativePath("auth")
public interface advService extends RemoteService {
    /**Registra un nuovo utente.
     *@param Titolo
     *@param Descrizione
     *@param DispOraria
     *@param nomeCompetenza;
     *@param mailUtente;
     *@param CostoPrestazione;
     */
    Annuncio addNewAdv(String Titolo,
                       String Descrizione,
                       String DispOraria,
                       String nomeCompetenza,
                       String mailUtente,
                       float CostoPrestazione) throws AuthException,IllegalArgumentException;

}