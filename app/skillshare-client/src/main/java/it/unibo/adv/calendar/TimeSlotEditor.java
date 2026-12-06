package it.unibo.adv.calendar;

import com.google.gwt.core.client.Scheduler;
import com.google.gwt.dom.client.Document;
import com.google.gwt.dom.client.Element;
import com.google.gwt.dom.client.EventTarget;
import com.google.gwt.dom.client.NativeEvent;
import com.google.gwt.event.dom.client.ContextMenuEvent;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.event.dom.client.MouseDownEvent;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.event.logical.shared.ValueChangeHandler;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.user.client.Event;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.ui.*;
import it.unibo.adv.AdvValidator;
import it.unibo.adv.TimeSlot;
import it.unibo.adv.Weekday;

import java.util.ArrayList;
import java.util.List;

/**
 * Widget per la modifica della disponibilità oraria come calendario settimanale.
 * <p> Il valore del widget è la lista delle fasce ({@link TimeSlot}) presenti nel calendario. </p>
 * <p> {@link ValueChangeEvent} viene lanciato a ogni creazione, modifica o rimozione di una fascia </p>
 * <p>Interazioni, previste con passi di {@link AdvValidator#SLOT_STEP_MINUTES} minuti:</p>
 * <ul>
 *     <li>trascinamento su una colonna: crea una fascia;</li>
 *     <li>trascinamento del bordo superiore o inferiore di una fascia: ne modifica inizio o fine;</li>
 *     <li>trascinamento di una fascia: la sposta, anche su un altro giorno;</li>
 *     <li>pulsante &times; di una fascia, o tasto destro su di essa: la rimuove;</li>
 *     <li>{@code Esc} durante un trascinamento: annulla il gesto.</li>
 * </ul>
 * <p> Le fasce orarie più brevi di {@link AdvValidator#MIN_SLOT_MINUTES} minuti vengono evidenziate </p>
 */
public class TimeSlotEditor extends TimeSlotCalendar implements HasValue<List<TimeSlot>>{
    /** Altezza in pixel di un passo nell'editor */
    private static final int PX_STEP = 4;
    /** Percentuale della colonna lasciata libera a destra delle fasce, per crearne altre */
    private static final int EDITOR_GUTTER_PERCENT = 10;
    private static final int START_VIEW_MINUTE = 60;
    /** Distanza, dal bordo inferiore o superiore del calendario, entro cui il trascinamento fa scorrere la vista. */
    private static final int SCROLL_EDGE_PX = 24;
    private static final int SCROLL_TICK_MS = 30;
    /** Velocità minima dello scorrimento automatico, in pixel per tick, appena il puntatore entra nella zona di bordo. */
    private static final int SCROLL_MIN_STEP_PX = 4;
    /** Velocità massima dello scorrimento automatico, in pixel per tick. */
    private static final int SCROLL_MAX_STEP_PX = 24;
    /** Orario mostrato in cima quando non ci sono fasce da mostrare. */
    private static final int DEFAULT_SCROLL_MINUTE = 8 * 60; // 8:00
    /** Fa scorrere la vista quando il puntatore, durante un gesto, è vicino al suo bordo superiore o inferiore. */
    private final Timer autoScroll = new Timer(){
        @Override
        public void run(){
            if (drag == null || !drag.moved) return; // non c'è un trascinamento in corso
            Element view = scrollArea();
            int top = view.getAbsoluteTop() - Window.getScrollTop() + headerHeight(); // le colonne iniziano sotto l'intestazione
            int bottom = top + view.getClientHeight();
            int scrollStepPx = 0;
            if (drag.clientY < top + SCROLL_EDGE_PX) // il puntatore è vicino al bordo superiore
                scrollStepPx = -scrollSpeed(top + SCROLL_EDGE_PX - drag.clientY);
            else if (drag.clientY > bottom - SCROLL_EDGE_PX)
                scrollStepPx = scrollSpeed(drag.clientY - (bottom - SCROLL_EDGE_PX));
            if (scrollStepPx == 0) return; // trascinamento interno ai bordi

            int before = view.getScrollTop(); // posizione prima dello scorrimento
            view.setScrollTop(before + scrollStepPx);
            if (view.getScrollTop() != before) updateDrag(drag.clientX, drag.clientY);
        }
    };
    private Drag drag;
    /** Handler per intercettare gli eventi del puntatore durante un gesto. */
    private HandlerRegistration dragPreview;
    /** Minuto da portare in cima alla vista */
    private int scrollMinute = DEFAULT_SCROLL_MINUTE;

    /** Costruisce un editor senza fasce. */
    public TimeSlotEditor(){
        super(PX_STEP, EDITOR_GUTTER_PERCENT, true);
        addStyleName("tse-edit");
        for (Weekday day : DAYS){
            DayColumn column = columnOf(day);
            column.addMouseDownHandler(event -> {
                if (isClickOnWidgetItself(event, column)) startCreate(day, event);
            });
        }
    }

    /**
     * Costruisce un editor con delle fasce già presenti, che l'utente può modificare.
     * @param initial le fasce iniziali; {@code null} equivale a nessuna fascia, le fasce {@code null} vengono ignorate
     * @implNote Non lancia {@link ValueChangeEvent}
     */
    public TimeSlotEditor(List<TimeSlot> initial){
        this();
        showSlots(initial);
    }

    /** Calcola la velocità di scorrimento in pixel per tick, in base a quanto il puntatore è oltre il bordo. */
    private static int scrollSpeed(int overshoot){
        return Math.min(SCROLL_MAX_STEP_PX, SCROLL_MIN_STEP_PX + overshoot / 2);
    }

    /**
     * Indice dello step per il minuto
     * @param minute il minuto da convertire
     * @return l'indice dello step
     */
    private static int stepIndex(double minute){
        return (int) Math.floor(Math.max(0, Math.min(minute, DAY_MINUTES - 1)) / STEP);
    }

    /**
     * Arrotonda i minuti al passo più vicino.
     * @param minutes i minuti da arrotondare
     * @return i minuti arrotondati
     */
    private static int roundToStep(double minutes){
        return (int) Math.round(minutes / STEP) * STEP;
    }

    /**
     * Verifica se l'evento di mouse down è avvenuto sul widget stesso.
     * @param event  l'evento di mouse down
     * @param widget il widget da verificare
     * @return {@code true} se l'evento è avvenuto sul widget,<br> {@code false} altrimenti
     */
    private static boolean isClickOnWidgetItself(MouseDownEvent event, Widget widget){
        EventTarget target = event.getNativeEvent().getEventTarget(); // l'elemento effettivo su cui è avvenuto il click
        return Element.is(target) && Element.as(target) == widget.getElement();
    }

    /**
     * Sostituisce le fasce del calendario, senza lanciare {@link ValueChangeEvent}.
     * @param value le nuove fasce; {@code null} equivale a nessuna fascia
     * @see HasValue
     */
    @Override
    public void setValue(List<TimeSlot> value){
        setValue(value, false);
    }

    /**
     * Sostituisce le fasce del calendario.
     * <p>Un trascinamento in corso viene annullato; il calendario mostra il primo orario occupato.</p>
     * @param value      le nuove fasce; {@code null} equivale a nessuna fascia, le fasce {@code null} vengono ignorate
     * @param fireEvents {@code true} per lanciare {@link ValueChangeEvent}
     * @see HasValue
     */
    @Override
    public void setValue(List<TimeSlot> value, boolean fireEvents){
        showSlots(value);
        if (fireEvents) fireValueChange();
    }

    /**
     * Annulla il gesto in corso, sostituisce le fasce e imposta la vista a partire da {@link #START_VIEW_MINUTE}
     * prima della fascia che inizia più presto
     */
    private void showSlots(List<TimeSlot> value){
        endDrag();
        super.setValue(value);

        scrollMinute = DEFAULT_SCROLL_MINUTE;
        if (!slots.isEmpty()){
            int earliest = DAY_MINUTES; // il massimo possibile, così la prima fascia lo abbassa
            for (TimeSlot slot : slots)
                earliest = Math.min(earliest, slot.getStartTime());
            scrollMinute = Math.max(0, earliest - START_VIEW_MINUTE);
        }
        scheduleScroll();
    }

    /** Porta la vista a partire da {@link #scrollMinute} una volta che l'esecuzione è completata. */
    private void scheduleScroll(){
        Scheduler.get().scheduleDeferred(() -> scrollArea().setScrollTop((int) px(scrollMinute)));
    }

    @Override
    protected void onLoad(){
        super.onLoad();
        scheduleScroll();
    }

    @Override
    protected void onUnload(){
        endDrag();
        super.onUnload();
    }

    /**
     * Registra un handler che verrà notificato a ogni creazione, modifica o rimozione di una fascia.
     * @param handler l'handler da registrare
     * @return la registrazione dell'handler
     */
    @Override
    public HandlerRegistration addValueChangeHandler(ValueChangeHandler<List<TimeSlot>> handler){
        return addHandler(handler, ValueChangeEvent.getType());
    }

    private void fireValueChange(){
        ValueChangeEvent.fire(this, getValue());
    }

    /**
     * Rimuove la fascia in posizione {@code index} e ridisegna il calendario.
     * @param index l'indice della fascia in {@code slots} da rimuovere; se non valido non fa nulla
     */
    private void removeSlot(int index){
        if (index < 0 || index >= slots.size()) return; // ultima guardia
        slots.remove(index);
        render();
        fireValueChange();
    }

    /**
     * Aggiunge al blocco gli handler necessari al ridimensionamento, il pulsante di rimozione
     * @see TimeSlotCalendar#decorateBlock(FlowPanel, Label, int, TimeSlot)
     */
    @Override
    protected void decorateBlock(FlowPanel block, Label body, int index, TimeSlot slot){
        body.addMouseDownHandler(event -> startAdjust(DragMode.MOVE, index, slot, event));

        Label topHandle = new Label();
        topHandle.setStyleName("tse-handle tse-handle-top");
        topHandle.addMouseDownHandler(event -> startAdjust(DragMode.RESIZE_START, index, slot, event));
        Label bottomHandle = new Label();
        bottomHandle.setStyleName("tse-handle tse-handle-bottom");
        bottomHandle.addMouseDownHandler(event -> startAdjust(DragMode.RESIZE_END, index, slot, event));

        Button remove = new Button("×");
        remove.setStyleName("tse-slot-remove");
        remove.setTitle("Rimuovi la fascia");
        remove.addClickHandler(event -> removeSlot(index));
        // scorciatoia: il tasto destro rimuove la fascia anche quando è troppo piccola per il pulsante
        block.addDomHandler(event -> {
            event.preventDefault();
            if (drag == null) removeSlot(index);
        }, ContextMenuEvent.getType());

        if (isPreview(index)) block.addStyleName("tse-slot-dragging");
        block.add(topHandle);
        block.add(bottomHandle);
        block.add(remove);
    }

    /** @return {@code true} se la fascia in posizione {@code index} è la forma provvisoria del gesto in corso */
    private boolean isPreview(int index){
        if (drag == null || drag.preview == null) return false;
        return index == (drag.index >= 0 ? drag.index : slots.size());
    }

    //    GESTI
    private void startCreate(Weekday day, MouseDownEvent event){
        if (drag != null || event.getNativeButton() != NativeEvent.BUTTON_LEFT) return;
        event.preventDefault();
        beginDrag(new Drag(DragMode.CREATE, -1, null, day, event));
    }

    /** Inizia un gesto di modifica di una fascia esistente, registrando l'handler per intercettare gli eventi del puntatore e della tastiera. */
    private void startAdjust(DragMode mode, int index, TimeSlot slot, MouseDownEvent event){
        if (drag != null || event.getNativeButton() != NativeEvent.BUTTON_LEFT) return;
        event.preventDefault();
        beginDrag(new Drag(mode, index, slot, slot.getDay(), event));
    }

    /** Inizia un gesto di trascinamento, registrando l'handler per intercettare gli eventi del puntatore e della tastiera. */
    private void beginDrag(Drag newDrag){
        drag = newDrag;
        dragPreview = Event.addNativePreviewHandler(this::handleDragEvent);
        Document.get().getBody().addClassName(drag.mode.cursorStyle);
        autoScroll.scheduleRepeating(SCROLL_TICK_MS);
    }

    /** Chiude il gesto in corso senza applicarlo. Il calendario non viene ridisegnato qui. */
    private void endDrag(){
        if (drag == null) return;
        Document.get().getBody().removeClassName(drag.mode.cursorStyle);
        dragPreview.removeHandler();
        dragPreview = null;
        autoScroll.cancel();
        drag = null;
    }

    /** Gestisce gli eventi del puntatore e della tastiera durante un gesto di trascinamento. */
    private void handleDragEvent(Event.NativePreviewEvent preview){
        if (drag == null) return;
        NativeEvent event = preview.getNativeEvent();
        switch (preview.getTypeInt()){
            case Event.ONMOUSEMOVE:
                event.preventDefault(); // niente selezione di testo
                drag.moved = true;
                updateDrag(event.getClientX(), event.getClientY());
                break;
            case Event.ONMOUSEUP:
                if (drag.moved) updateDrag(event.getClientX(), event.getClientY());
                finishDrag();
                break;
            case Event.ONKEYDOWN:
                if (event.getKeyCode() == KeyCodes.KEY_ESCAPE){
                    endDrag();
                    render();
                }
                break;
            default:
        }
    }

    /** Aggiorna la forma provvisoria della fascia per la posizione del puntatore. */
    private void updateDrag(int clientX, int clientY){
        drag.clientX = clientX;
        drag.clientY = clientY;

        TimeSlot slot = drag.mode.preview(drag, clientX, clientY);
        if (slot == null || slot.equals(drag.preview)) return;

        drag.preview = slot;
        List<TimeSlot> shownSlots = new ArrayList<>(slots);
        if (drag.index >= 0) shownSlots.set(drag.index, drag.preview);
        else shownSlots.add(drag.preview);
        render(shownSlots); // visualizza l'anteprima senza modificare le fasce reali finché il gesto non è completato
    }

    /** Applica il gesto: aggiorna le fasce e notifica la modifica se c'è stata. */
    private void finishDrag(){
        Drag finished = drag;
        endDrag();

        boolean changed = false;
        TimeSlot result = finished.preview;
        if (result != null){
            if (finished.index < 0){    // fascia nuova
                slots.add(result);
                changed = true;
            } else if (!result.equals(finished.original)){ // fascia modificata
                slots.set(finished.index, result);
                changed = true;
            }
        }
        if (finished.preview != null) render(); // senza forma provvisoria non è stato disegnato nulla
        if (changed) fireValueChange();
    }

    /**
     * Modalità di trascinamento: creazione, spostamento, ridimensionamento.
     * <p>
     * Ogni modalità calcola la forma provvisoria della fascia per la posizione del puntatore
     * e quale cursore mostrare durante il gesto.
     * </p>
     */
    private enum DragMode{
        /** Crea una fascia trascinando su una colonna: comprende il passo di partenza e quello di arrivo. */
        CREATE("tse-drag-create"){
            @Override
            TimeSlot preview(Drag drag, int clientX, int clientY){
                if (!drag.active && Math.abs(clientY - drag.startY) < PX_STEP) return null;
                drag.active = true; // il trascinamento è abbastanza lungo da produrre una fascia
                return new TimeSlot(drag.day,
                        stepIndex(Math.min(drag.grabMinute, drag.pointerMinute(clientY))) * STEP,
                        (stepIndex(Math.max(drag.grabMinute, drag.pointerMinute(clientY))) + 1) * STEP
                );
            }
        },
        /** Sposta la fascia, anche su un altro giorno. */
        MOVE("tse-drag-move"){
            @Override
            TimeSlot preview(Drag drag, int clientX, int clientY){
                int duration = drag.original.getDuration();
                int start = Math.max(0, Math.min(
                        drag.original.getStartTime() + roundToStep(drag.shift(clientY)),
                        DAY_MINUTES - duration));
                return new TimeSlot(drag.dayUnder(clientX), start, start + duration);
            }
        },
        /** Sposta l'inizio della fascia. */
        RESIZE_START("tse-drag-resize"){
            @Override
            TimeSlot preview(Drag drag, int clientX, int clientY){
                return new TimeSlot(drag.original.getDay(),
                        Math.max(0, Math.min(
                                drag.original.getStartTime() + roundToStep(drag.shift(clientY)),
                                drag.original.getEndTime() - STEP)),
                        drag.original.getEndTime()
                );
            }
        },
        /** Sposta la fine della fascia. */
        RESIZE_END("tse-drag-resize"){
            @Override
            TimeSlot preview(Drag drag, int clientX, int clientY){
                return new TimeSlot(drag.original.getDay(), drag.original.getStartTime(),
                        Math.min(DAY_MINUTES, Math.max(drag.original.getEndTime() + roundToStep(drag.shift(clientY)), drag.original.getStartTime() + STEP))
                );
            }
        };

        private final String cursorStyle;

        DragMode(String cursorStyle){
            this.cursorStyle = cursorStyle;
        }

        /**
         * Calcola la forma provvisoria della fascia.
         * @param drag    il gesto in corso
         * @param clientX ascissa del puntatore
         * @param clientY ordinata (inversa) del puntatore
         * @return la forma provvisoria
         */
        abstract TimeSlot preview(Drag drag, int clientX, int clientY);
    }

    /** Gesto di trascinamento in corso. */
    private final class Drag{
        final DragMode mode;
        /** Posizione in {@code slots} della fascia modificata, -1 se la fascia è nuova. */
        final int index;
        /** Fascia prima del gesto, {@code null} se la fascia è nuova. */
        final TimeSlot original;
        /** Giorno in cui è iniziato il gesto. */
        final Weekday day;
        /** Ordinata del puntatore all'inizio del gesto. */
        final int startY;
        /** Minuto sotto il puntatore all'inizio del gesto. */
        final double grabMinute;

        int clientX;
        int clientY;
        /** {@code true} dopo il primo movimento del puntatore. */
        boolean moved;
        /** {@code true} dopo che il puntatore si è spostato abbastanza da produrre (CREATE) una forma provvisoria. */
        boolean active;
        /** Forma provvisoria della fascia; {@code null} finché il gesto non ha prodotto nulla. */
        TimeSlot preview;

        Drag(DragMode mode, int index, TimeSlot original, Weekday day, MouseDownEvent event){
            this.mode = mode;
            this.index = index;
            this.original = original;
            this.day = day;
            this.startY = event.getClientY();
            this.clientX = event.getClientX();
            this.clientY = event.getClientY();
            this.grabMinute = minuteAt(day, startY);
        }

        /** Minuto sotto il puntatore, nella colonna del giorno in cui è iniziato il gesto. */
        double pointerMinute(int clientY){
            return minuteAt(day, clientY);
        }

        /** Spostamento del puntatore dall'inizio del gesto, in minuti. */
        double shift(int clientY){
            return pointerMinute(clientY) - grabMinute;
        }

        /** Giorno la cui colonna sta sotto il puntatore, o la più vicina. */
        Weekday dayUnder(int clientX){
            return dayAt(clientX);
        }
    }
}
