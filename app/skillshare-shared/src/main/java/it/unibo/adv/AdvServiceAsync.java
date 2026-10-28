package it.unibo.adv;

import com.google.gwt.user.client.rpc.AsyncCallback;

public interface AdvServiceAsync {
    void addNewAdv(String Titolo,
                       String Descrizione,
                       String DispOraria,
                       String nomeCompetenza,
                       String mailUtente,
                       float CostoPrestazione,
                        AsyncCallback<Advert> callback);
}
