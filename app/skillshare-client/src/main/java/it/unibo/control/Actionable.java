package it.unibo.control;

import com.google.gwt.dom.client.Style;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.event.dom.client.KeyDownEvent;
import com.google.gwt.user.client.ui.IsWidget;
import com.google.gwt.user.client.ui.Widget;

/** Widget che si può rendere un controllo, senza che sappia cosa aprirà. */
public interface Actionable extends IsWidget {

    /**
     * Rende il widget un controllo:
     * <p>
     * raggiungibile con {@code Tab} e si attiva con il <i>clic</i>, con {@code Invio} e con la <i>barra spaziatrice</i>.
     * </p>
     * @param label  descrizione dell'azione, mostrata come suggerimento
     * @param action azione eseguita all'attivazione
     */
    default void setAction(String label, Runnable action) {
        Widget widget = asWidget();
        widget.getElement().setTabIndex(0);
        widget.getElement().setAttribute("role", "button");
        widget.setTitle(label);
        widget.getElement().getStyle().setCursor(Style.Cursor.POINTER);
        widget.addDomHandler(event -> action.run(), ClickEvent.getType());
        widget.addDomHandler(event -> {
            int key = event.getNativeKeyCode();
            if (key == KeyCodes.KEY_ENTER || key == KeyCodes.KEY_SPACE) {
                event.preventDefault();
                action.run();
            }
        }, KeyDownEvent.getType());
    }
}
