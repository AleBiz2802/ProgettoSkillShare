package it.unibo.adv.calendar;

import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.event.dom.client.KeyDownEvent;
import com.google.gwt.event.logical.shared.HasSelectionHandlers;
import com.google.gwt.event.logical.shared.SelectionEvent;
import com.google.gwt.event.logical.shared.SelectionHandler;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import it.unibo.adv.TimeSlot;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Widget per selezionare una fascia ({@link TimeSlot}) tra quelle mostrate nel calendario settimanale.
 * <p>
 * Il valore ({@link #getValue()}) resta la lista delle fasce mostrate, come in {@link TimeSlotCalendar}; la fascia
 * scelta è {@link #getSelected()}.
 * </p>
 * <p>
 * La scelta si fa con un clic sulla fascia, oppure con {@code Invio} quando ha il focus.
 * {@link SelectionEvent} viene lanciato a ogni cambio della fascia scelta da parte dell'utente.
 * </p>
 */
public class TimeSlotSelector extends TimeSlotCalendar implements HasSelectionHandlers<TimeSlot> {
    /** Altezza in pixel di un passo nel selettore */
    private static final int PX_STEP = 3;
    /**
     * Blocchi disegnati, per posizione della fascia in {@code slots}: permettono di aggiornare la scelta senza
     * ridisegnare
     */
    private final Map<Integer,FlowPanel> blocks = new HashMap<>();
    private TimeSlot selected;

    /** Costruisce un selettore senza fasce. */
    public TimeSlotSelector() {
        super(PX_STEP, 0, false);
        addStyleName("tss-select");
    }

    /**
     * Costruisce un selettore che mostra le fasce indicate, nessuna scelta.
     * @param timeSlots le fasce da mostrare; {@code null} equivale a nessuna fascia, le fasce {@code null} vengono
     *                  ignorate
     */
    public TimeSlotSelector(List<TimeSlot> timeSlots) {
        this();
        setValue(timeSlots);
    }

    /**
     * Sostituisce le fasce mostrate;
     * <p> Se esisteva una fascia scelta, viene mantenuta se ancora presente in {@code slots} </p>
     * @param slots le nuove fasce; {@code null} equivale a nessuna fascia, le fasce {@code null} vengono ignorate
     * @implNote Non lancia {@link SelectionEvent}
     */
    @Override
    public void setValue(List<TimeSlot> slots) {
        blocks.clear();
        if (selected != null && (slots == null || !slots.contains(selected))) {
            selected = null;
        }
        super.setValue(slots);
    }

    /** @return la fascia scelta, {@code null} se nessuna */
    public TimeSlot getSelected() {
        return selected;
    }

    /**
     * Seleziona una fascia.
     * @param slot       la fascia da scegliere; {@code null} o una fascia non mostrata equivalgono a nessuna scelta
     * @param fireEvents {@code true} per lanciare {@link SelectionEvent} se la scelta cambia
     */
    public void setSelected(TimeSlot slot, boolean fireEvents) {
        select(slot != null && slots.contains(slot) ? slot : null, fireEvents);
    }

    /**
     * Registra un handler che verrà notificato a ogni cambio della fascia scelta dall'utente.
     * @param handler l'handler da registrare
     * @return la registrazione dell'handler
     */
    @Override
    public HandlerRegistration addSelectionHandler(SelectionHandler<TimeSlot> handler) {
        return addHandler(handler, SelectionEvent.getType());
    }

    /** Rende il blocco della fascia scelto con un clic o dalla tastiera */
    @Override
    void decorateBlock(FlowPanel block, Label body, int index, TimeSlot slot) {
        blocks.put(index, block);
        block.getElement().setTabIndex(0);
        block.addDomHandler(event -> select(slot, true), ClickEvent.getType());
        block.addDomHandler(event -> {
            int key = event.getNativeKeyCode();
            if (key == KeyCodes.KEY_ENTER) {
                event.preventDefault();
                select(slot, true);
            }
        }, KeyDownEvent.getType());
        showSelection(block, slot);
    }

    /** Cambia la fascia scelta e aggiorna i blocchi disegnati, senza ridisegnarli per non perdere il focus. */
    private void select(TimeSlot slot, boolean fireEvents) {
        if (Objects.equals(slot, selected)) {
            return; // se slot = selected non c'è nulla da fare
        }
        selected = slot;
        for (Map.Entry<Integer,FlowPanel> entry : blocks.entrySet()) {
            if (entry.getKey() < slots.size()) {
                showSelection(entry.getValue(), slots.get(entry.getKey()));
            }
        }
        if (fireEvents) {
            SelectionEvent.fire(this, selected);
        }
    }

    /** Mostra se il blocco è quello della fascia scelta */
    private void showSelection(FlowPanel block, TimeSlot slot) {
        boolean isSelected = slot.equals(selected);
        block.setStyleName("tsc-slot-selected", isSelected);
    }
}
