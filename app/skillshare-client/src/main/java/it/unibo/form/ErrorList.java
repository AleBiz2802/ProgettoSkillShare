package it.unibo.form;

import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;

/** Elenco di messaggi di errore di un modulo. */
public class ErrorList extends FlowPanel{
    static{
        StyleInjector.inject(FormResources.INSTANCE.css().getText());
    }

    public ErrorList(){
        setStyleName("form-errors");
    }

    /**
     * Aggiunge un messaggio all'elenco.
     * @param message il messaggio da mostrare
     */
    public void show(String message){
        Label label = new Label(message);
        label.setStyleName("form-error");
        add(label);
    }
}
