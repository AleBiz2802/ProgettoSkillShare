package it.unibo.form;

import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.ui.Anchor;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;

/** Riquadro con un messaggio di errore e, se serve, un collegamento per rimediare. */
public class ErrorBox extends FlowPanel{
    static{
        StyleInjector.inject(FormResources.INSTANCE.css().getText());
    }

    /**
     * Crea il riquadro.
     * @param message il messaggio da mostrare
     */
    public ErrorBox(String message){
        setStyleName("form-error-box");
        add(new Label(message));
    }

    /**
     * Mostra o nasconde il riquadro mantenendone lo spazio, così il contenuto vicino non si sposta.
     * <p>
     * Quando viene mostrato entra scorrendo dal bordo della finestra più vicino, a destra o a sinistra;
     * il contenitore della pagina deve avere la classe {@code form-page}, per non far comparire barre di scorrimento.
     * </p>
     * @param shown {@code true} per mostrarlo
     */
    public void setShown(boolean shown){
        removeStyleName("form-error-box-entering");
        if (!shown){
            addStyleName("form-error-box-hidden");
            return;
        }
        removeStyleName("form-error-box-hidden");
        int left = getAbsoluteLeft();
        int width = getOffsetWidth();
        int windowWidth = Window.getClientWidth();
        boolean fromRight = left + width / 2 > windowWidth / 2; // entra da destra se il centro del riquadro è a destra del centro della finestra
        int shift = fromRight ? windowWidth - left : -(left + width); // distanza da percorrere per far entrare il riquadro dal bordo della finestra
        // Posizione di partenza, senza transizione; la lettura di getOffsetWidth() la applica prima che la transizione venga attivata
        getElement().getStyle().setProperty("transform", "translateX(" + shift + "px)");
        getOffsetWidth();
        addStyleName("form-error-box-entering");
        getElement().getStyle().clearProperty("transform");
    }

    /**
     * Aggiunge sotto il messaggio un collegamento.
     * @param text   il testo del collegamento
     * @param action l'azione eseguita al clic
     */
    public void addLink(String text, Runnable action){
        Anchor link = new Anchor(text);
        link.setStyleName("link");
        link.addClickHandler(event -> action.run());
        add(link);
    }
}
