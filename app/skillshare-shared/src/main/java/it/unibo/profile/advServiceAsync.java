package it.unibo.profile;

import com.google.gwt.user.client.rpc.AsyncCallback;

public interface advServiceAsync {
    void addNewAdv(String Titolo,
                       String Descrizione,
                       String DispOraria,
                       String nomeCompetenza,
                       String mailUtente,
                       float CostoPrestazione,
                        AsyncCallback<Annuncio> callback);
}
