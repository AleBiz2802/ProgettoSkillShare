package it.unibo.profile;

import java.util.List;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;

import it.unibo.announcement.AnnouncementService;
import it.unibo.announcement.AnnouncementServiceAsync;
import it.unibo.announcement.Annuncio;

public class MieiAnnunciGUI {

    private final AnnouncementServiceAsync announcementService =GWT.create(AnnouncementService.class);

    public void Mostra(){
        RootPanel.get().clear();
        VerticalPanel mainPanel = new VerticalPanel();
        mainPanel.setSpacing(10);

        HTML title = new HTML("<h1>I miei annunci</h1>");
        Label resultMessage = new Label();

        VerticalPanel annunciPanel = new VerticalPanel();
        annunciPanel.setSpacing(10);

        mainPanel.add(title);
        mainPanel.add(resultMessage);
        mainPanel.add(annunciPanel);

        RootPanel.get().add(mainPanel);

        resultMessage.setText("Caricamento annunci...");
        
        announcementService.getMieiAnnunci(new AsyncCallback<List<Annuncio>>() {

            @Override
            public void onFailure(Throwable caught) {
                resultMessage.setText("Caricamento dei tuoi annunci fallito, riprova piu' tardi");
            }

            @Override
            public void onSuccess(List<Annuncio> annunci) {
               annunciPanel.clear();
               if(annunci ==null|| annunci.isEmpty()){
                    resultMessage.setText("Non hai nessun annuncio pubblicato");
                    return;
               }
               for(Annuncio annuncio : annunci){
                    VerticalPanel card = new VerticalPanel();
                    card.setSpacing(5);

                    Label titolo = new Label(annuncio.getTitolo());

                    Label descrizione =new Label(annuncio.getDescrizione());

                     card.add(titolo);
                    card.add(descrizione);

                    annunciPanel.add(card);
               }

            }

        });

    }
    
}
