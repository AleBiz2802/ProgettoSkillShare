package it.unibo.adv;

import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.PopupPanel;
import it.unibo.App;

public class DeleteAdvPopUp extends PopupPanel {
    private static final String GENERIC_ERROR = "Si è verificato un errore, riprova più tardi";

    private Advert adv;
    private AdvServiceAsync advService;
    private Runnable onDeleted;
    public DeleteAdvPopUp() {
        super(false, true);
        addStyleName("delete-popup");
        setGlassEnabled(true);
        setGlassStyleName("delete-popup-glass");

        FlowPanel content = new FlowPanel();
        content.setStyleName("delete-popup-content");

        Label message = new Label("Eliminare l'annuncio?");
        message.setStyleName("delete-popup-message");

        Button cancelBtn = new Button("Annulla");
        cancelBtn.setStyleName("delete-popup-cancel-btn");
        cancelBtn.addClickHandler(new ClickHandler() {
            @Override
            public void onClick(ClickEvent event) {
                hide();
            }
        });

        Button confirmBtn = new Button("Conferma");
        confirmBtn.setStyleName("delete-popup-confirm-btn");
        confirmBtn.addClickHandler(new ClickHandler() {
            @Override
            public void onClick(ClickEvent event) {
                advService.removeAdvert(adv.getId(), new AsyncCallback() {
                    @Override
                    public void onSuccess(Object result) {
                        hide();
                        if (onDeleted != null) onDeleted.run();
                    }
                    @Override
                    public void onFailure(Throwable caught) {
                        if (App.redirectIfSessionExpired(caught)) {
                            hide();
                            return;
                        }
                        confirmBtn.setVisible(false);
                        cancelBtn.setText("Chiudi");
                        if (caught instanceof AdvException advException && advException.getErrors().contains(AdvError.ADVERT_NOT_AVAILABLE)) {
                            message.setText(AdvError.ADVERT_NOT_AVAILABLE.getMessage());
                            if (onDeleted != null) onDeleted.run();
                        } else {
                            message.setText(GENERIC_ERROR);
                        }
                    }
                });

            }
        });

        FlowPanel buttons = new FlowPanel();
        buttons.setStyleName("delete-popup-buttons");
        buttons.add(cancelBtn);
        buttons.add(confirmBtn);

        content.add(message);
        content.add(buttons);
        setWidget(content);
    }

    public void setAdv(Advert adv) {
        this.adv = adv;
    }

    public void setService(AdvServiceAsync advService){
        this.advService = advService;
    }
    public void setOnDeleted (Runnable run){
        this.onDeleted = run;
    }

}