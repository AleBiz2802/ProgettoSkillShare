package it.unibo.adv.calendar;

import com.google.gwt.dom.client.Element;
import com.google.gwt.dom.client.Style;
import com.google.gwt.dom.client.Style.Unit;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.TakesValue;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.ui.*;
import it.unibo.adv.AdvError;
import it.unibo.adv.AdvValidator;
import it.unibo.adv.TimeSlot;
import it.unibo.adv.Weekday;

import java.util.ArrayList;
import java.util.List;

/**
 * Widget per la vista del Calendario settimanale dei ({@link TimeSlot}) in sola lettura
 * <p> Le fasce più brevi di {@link AdvValidator#MIN_SLOT_MINUTES} minuti sono evidenziate. </p>
 * <p> Mostra solo le ore occupate dalle fasce, con un'ora di margine per lato. </p>
 * <b>Responsiveness</b>: con poco spazio riduce i caratteri e usa le iniziali dei giorni. </p>
 * <p>Per <i>modificare</i> le fasce si usa {@link TimeSlotEditor}.</p>
 * @implSpec Si adatta alla larghezza del contenitore in cui è inserito, non a quella della finestra e occupa
 * tutta la larghezza disponibile: nel contenitore, deve avere una larghezza definita
 */
public class TimeSlotCalendar extends Composite implements TakesValue<List<TimeSlot>>{
    static final Weekday[] DAYS = Weekday.values();
    static final int STEP = AdvValidator.SLOT_STEP_MINUTES;
    static final int DAY_MINUTES = AdvValidator.MINUTES_PER_DAY;
    /** Altezza in pixel di un passo nella vista */
    private static final int VIEW_PX_STEP = 3;
    /** Percentuale della colonna lasciata libera a destra delle fasce nella vista: nessuna */
    private static final int VIEW_GUTTER_PERCENT = 0;
    /** Orario mostrato dalla vista vuota */
    private static final int EMPTY_FIRST_MINUTE = 8 * 60;   // 8
    private static final int EMPTY_LAST_MINUTE = 18 * 60;   // 18
    /** Durata minima dell'intervallo mostrato dalla vista. */
    private static final int MIN_RANGE_MINUTES = 3 * 60;    // 3 ore

    private final FlowPanel[] dayHeadings =new FlowPanel[DAYS.length];

    static {
        StyleInjector.inject(CalendarResources.INSTANCE.css().getText());
    }

    final List<TimeSlot> slots = new ArrayList<>();
    private final int pxStep;
    private final int gutterPercent;
    private final boolean fullDay;
    private final FlowPanel scroll = new FlowPanel();
    /** Cella d'angolo, la prima dell'intestazione: serve a misurarne l'altezza */
    private final Label cornerCell = label("tsc-corner-cell", "");
    private final FlowPanel hourAxis = new FlowPanel();
    private final DayColumn[] columns = new DayColumn[DAYS.length];
    private int firstMinute = -1;
    private int lastMinute = -1;

    /** Costruisce un calendario senza fasce */
    public TimeSlotCalendar(){
        this(VIEW_PX_STEP, VIEW_GUTTER_PERCENT, false);
    }

    /**
     * Costruisce un calendario che mostra le fasce indicate
     * @param timeSlots le fasce da mostrare; {@code null} equivale a nessuna fascia, le fasce {@code null} vengono ignorate
     */
    public TimeSlotCalendar(List<TimeSlot> timeSlots){
        this(VIEW_PX_STEP, VIEW_GUTTER_PERCENT, false);
        load(timeSlots);
    }

    /**
     * Costruisce il calendario
     * @param pxStep        altezza in pixel di un passo di {@link #STEP} minuti
     * @param gutterPercent percentuale della colonna lasciata libera a destra delle fasce
     * @param fullDay       {@code true} per mostrare tutta la giornata, {@code false} per le sole ore occupate dalle fasce
     */
    TimeSlotCalendar(int pxStep, int gutterPercent, boolean fullDay){
        this.pxStep = pxStep;
        this.gutterPercent = gutterPercent;
        this.fullDay = fullDay;

        FlowPanel grid = new FlowPanel();
        grid.setStyleName("tsc-grid");
        grid.add(cornerCell);
        for (Weekday day : DAYS) {
            dayHeadings[day.ordinal()] = createDayName(day);
            grid.add(dayHeadings[day.ordinal()]);
        }   // Produce l'intera prima riga, con le intestazioni dei giorni
            

        hourAxis.setStyleName("tsc-hours");
        grid.add(hourAxis);

        for (Weekday day : DAYS){  // Produce le colonne dei giorni, con lo sfondo e le fasce orarie (strutturali)
            columns[day.ordinal()] = new DayColumn();
            grid.add(columns[day.ordinal()]);
        }
        scroll.setStyleName("tsc-scroll");  // posizione relativa
        scroll.add(grid);
        FlowPanel root = new FlowPanel();
        root.setStyleName("tsc");
        root.add(scroll);

        initWidget(root);
        fitRange();
    }

    /** Intestazione di una colonna */
    private static FlowPanel createDayName(Weekday day){
        FlowPanel name = new FlowPanel();
        name.setStyleName("tsc-dayname");
        name.setTitle(day.getFullName()); // tooltip con il nome intero
        //  Il dayname visualizzato è gestito nel css
        name.add(inlineLabel("tsc-dayname-long", day.getShortName()));
        name.add(inlineLabel("tsc-dayname-short", day.getInitial()));
        return name;
    }

    /** Aggiorna l'intestazione del giorno con la relativa data. */
    protected void setDayHeading(Weekday day, String date) {

        FlowPanel heading = dayHeadings[day.ordinal()];
        heading.clear();

        heading.add(inlineLabel(
            "tsc-dayname-long",
            day.getShortName()
        ));

        heading.add(inlineLabel(
            "tsc-dayname-short",
            day.getInitial()
        ));

        heading.add(label("tsc-day-date", date));
    }

    /** Ordina le fasce di un giorno per orario di inizio, con le più lunghe prima a parità di inizio. */
    private static void sortByTime(List<PlacedSlot> daySlots){
        daySlots.sort((a, b) -> {
            TimeSlot x = a.slot;
            TimeSlot y = b.slot;
            if (x.getStartTime() != y.getStartTime())
                return Integer.compare(x.getStartTime(), y.getStartTime());
            if (x.getEndTime() != y.getEndTime())
                return Integer.compare(y.getEndTime(), x.getEndTime()); // a parità di inizio, la più lunga per prima
            return Integer.compare(a.slotIndex, b.slotIndex); // caso di fasce identiche
        });
    }

//  API PER L'EDITOR (package-private)

    /**
     * Affianca le fasce sovrapposte di un giorno.
     * <p>
     * Le fasce che si sovrappongono formano un <i>gruppo</i>: ognuna occupa
     * la prima posizione libera e le posizioni del gruppo si dividono la larghezza della colonna.
     * </p>
     * <p> Le fasce orarie adiacenti (una finisce quando l'altra inizia) non si sovrappongono. </p>
     * @param daySlots fasce del giorno, ordinate per orario di inizio;
     *                 a ognuna viene assegnata la posizione nel gruppo e la dimensione del gruppo
     * @implNote Prevede che {@code daySlots} sia ordinata
     */
    private static void assignGroupPositions(List<PlacedSlot> daySlots){
        List<PlacedSlot> group = new ArrayList<>();
        List<Integer> endOfPosition = new ArrayList<>(); // fine dell'ultima fascia di ogni posizione del gruppo
        int groupEnd = Integer.MIN_VALUE;

        for (PlacedSlot placed : daySlots){
            TimeSlot slot = placed.slot;
            if (slot.getStartTime() >= groupEnd){  // Se esiste un gruppo precedente, lo chiude
                closeGroup(group, endOfPosition.size());
                group.clear();
                endOfPosition.clear();
            }
            int position = 0; // cerca la prima posizione libera
            while (position < endOfPosition.size() && endOfPosition.get(position) > slot.getStartTime())
                position++;
            if (position == endOfPosition.size()) // nuova position
                endOfPosition.add(slot.getEndTime());
            else endOfPosition.set(position, slot.getEndTime());

            placed.indexInGroup = position;
            group.add(placed);
            groupEnd = Math.max(groupEnd, slot.getEndTime());
        }
        closeGroup(group, endOfPosition.size()); // chiude l'ultimo gruppo
    }

    /** Affianca le fasce di uno stesso gruppo */
    private static void closeGroup(List<PlacedSlot> group, int size){
        for (PlacedSlot placed : group)
            placed.groupSize = size;
    }

    /** Orario nella forma {@code hh:mm} */
    public static String formatTime(int minutes){
        int hours = minutes / 60;
        int mins = minutes % 60;
        return (hours < 10 ? "0" : "") + hours + ":" + (mins < 10 ? "0" : "") + mins;
    }

    /** Crea un'etichetta con il testo e lo stile indicati. */
    private static Label label(String styleName, String text){
        Label label = new Label(text);
        label.setStyleName(styleName);
        return label;
    }

    private static InlineLabel inlineLabel(String styleName, String text){
        InlineLabel label = new InlineLabel(text);
        label.setStyleName(styleName);
        return label;
    }

//    COSTRUZIONE

    /** Aggiorna le fasce orarie mostrate e ridisegna il calendario */
    private void load(List<TimeSlot> timeSlots){
        slots.clear();
        if (timeSlots != null)
            for (TimeSlot slot : timeSlots)
                if (slot != null) slots.add(slot);

        fitRange();
        render();
    }

    /**
     * Personalizza il blocco di una fascia appena creato; la vista non aggiunge nulla.
     * @param block il blocco, che contiene già {@code body}
     * @param body  l'etichetta con l'intervallo orario
     * @param index posizione della fascia nella lista che si sta disegnando
     * @param slot  la fascia
     */
    protected void decorateBlock(FlowPanel block, Label body, int index, TimeSlot slot){
    }

    /** @return la colonna del giorno indicato */
    DayColumn columnOf(Weekday day){
        return columns[day.ordinal()];
    }

    /** Elemento che scorre verticalmente nell'editor. */
    Element scrollArea(){
        return scroll.getElement();
    }

    /**
     * Altezza in pixel dell'intestazione dei giorni, che resta fissa in cima all'area che scorre e ne copre la parte alta.
     * @return l'altezza attuale, misurata sulla pagina; {@code 0} se il calendario non è nella pagina
     */
    int headerHeight(){
        return cornerCell.getOffsetHeight();
    }

    /** Minuto della colonna del giorno indicato che si trova all'altezza {@code clientY} dello schermo. */
    double minuteAt(Weekday day, int clientY){
        Element column = columns[day.ordinal()].getElement();
        return (clientY + Window.getScrollTop() - column.getAbsoluteTop()) * STEP / (double) pxStep + firstMinute;
    }

//    VISUALIZZAZIONE

    /** Giorno la cui colonna si trova all'ascissa {@code clientX} dello schermo, o la più vicina. */
    Weekday dayAt(int clientX){
        int pageX = clientX + Window.getScrollLeft();
        for (Weekday day : DAYS){
            Element column = columns[day.ordinal()].getElement();
            if (pageX < column.getAbsoluteLeft() + column.getOffsetWidth()) return day;
        }
        return DAYS[DAYS.length - 1];
    }

    /** Sceglie le ore mostrate: tutta la giornata, oppure solo quelle occupate dalle fasce */
    private void fitRange(){
        if (!fullDay){
            int first = DAY_MINUTES; // il massimo possibile
            int last = 0;
            for (TimeSlot slot : slots){ // Cerca il primo e l'ultimo minuto occupato dalle fasce
                first = Math.min(first, slot.getStartTime());
                last = Math.max(last, slot.getEndTime());
            }
            if (first >= last){ // Correzione per il caso di nessuna fascia
                first = EMPTY_FIRST_MINUTE;
                last = EMPTY_LAST_MINUTE;
            } else{ // Arrotonda all'ora precedente e successiva, con un'ora di margine
                first = Math.max(0, first / 60 * 60 - 60);
                last = Math.min(DAY_MINUTES, (last + 59) / 60 * 60 + 60);
            }
            int missing = MIN_RANGE_MINUTES - (last - first);
            // Se l'intervallo è minore di 3 ore, lo allarga a 3 ore, senza uscire dai limiti della giornata
            if (missing > 0){
                last = Math.min(DAY_MINUTES, last + missing);
                first = Math.max(0, last - MIN_RANGE_MINUTES);
            }
            showRange(first, last);
        } else showRange(0, DAY_MINUTES);
    }

    /** Mostra le ore indicate e, se cambiano, ricostruisce asse e righe orarie */
    private void showRange(int first, int last){
        if (first == firstMinute && last == lastMinute) return;
        firstMinute = first;
        lastMinute = last;
        fillScale();
    }

    /** Disegna l'asse delle ore e le righe orarie */
    private void fillScale(){
        hourAxis.clear();

        String height = (60 / STEP * pxStep) + "px"; // altezza in px di ogni ora
        int firstHour = firstMinute / 60;
        int lastHour = lastMinute / 60;
        for (int hour = firstHour; hour < lastHour; hour++){
            Label hourLabel = label("tsc-hour-label", hour == firstHour ? "" : String.valueOf(hour));
            hourLabel.setHeight(height);
            hourAxis.add(hourLabel);
        }
        for (DayColumn column : columns) // Disegna le "celle" orarie
            column.fillHourRows(lastHour - firstHour, height);
    }

    /**
     * Crea il blocco visivo di una fascia da aggiungere alla colonna del giorno
     * @param placed la fascia da visualizzare, con i campi assegnati da {@link #assignGroupPositions(List)}
     * @return il blocco visivo della fascia
     */
    private Widget createBlock(PlacedSlot placed){
        TimeSlot slot = placed.slot;
        String range = formatTime(slot.getStartTime()) + "–" + formatTime(slot.getEndTime());

        String title = slot.getDay().getFullName() + " " + range;
        Label body = label("tsc-slot-body", range);
        FlowPanel block = new FlowPanel();
        block.setStyleName("tsc-slot");
        block.setTitle(title);
        if (slot.getDuration() < AdvValidator.MIN_SLOT_MINUTES){ // evidenzia le fasce troppo brevi
            block.addStyleName("tsc-slot-short");
            block.setTitle(title + "\n" + AdvError.TIME_SLOT_TOO_SHORT.getMessage());
        }
        block.add(body);
        decorateBlock(block, body, placed.slotIndex, slot); // ridefinito da TimeSlotEditor per aggiungere i controlli di modifica

        double slotWidth = (100.0 - gutterPercent) / placed.groupSize;
        Style style = block.getElement().getStyle();
        style.setTop(px(slot.getStartTime() - firstMinute), Unit.PX);
        style.setHeight(px(Math.max(0, slot.getDuration())), Unit.PX);
        style.setLeft(placed.indexInGroup * slotWidth, Unit.PCT);
        style.setWidth(slotWidth, Unit.PCT);
        return block;
    }

//  UTILITÀ

    /** Ridisegna le fasce mostrate. */
    void render(){
        render(slots);
    }

    /**
     * Disegna le fasce indicate al posto di quelle in {@code slots}, ad esempio con la forma provvisoria
     * di una fascia in modifica. Le fasce sovrapposte sono affiancate: vedi {@link #assignGroupPositions(List)}.
     * @param shownSlots le fasce da disegnare; la posizione nella lista è l'indice passato a {@link #decorateBlock}
     */
    void render(List<TimeSlot> shownSlots){
        for (Weekday day : DAYS){
            DayColumn column = columns[day.ordinal()];
            column.clearSlots();

            List<PlacedSlot> daySlots = new ArrayList<>();
            for (int i = 0; i < shownSlots.size(); i++)
                if (shownSlots.get(i).getDay() == day)
                    daySlots.add(new PlacedSlot(i, shownSlots.get(i)));

            sortByTime(daySlots);
            assignGroupPositions(daySlots);

            for (PlacedSlot placed : daySlots)
                column.add(createBlock(placed));
        }
    }

    /** Distanza verticale in pixel corrispondente a un intervallo in minuti. */
    double px(int minutes){
        return minutes * pxStep / (double) STEP;
    }

    /**
     * Restituisce le fasce mostrate.
     * @return una copia della lista delle fasce
     * @see TakesValue
     */
    @Override
    public List<TimeSlot> getValue(){
        return new ArrayList<>(slots);
    }

    /**
     * Sostituisce le fasce mostrate.
     * @param value le nuove fasce; {@code null} equivale a nessuna fascia, le fasce {@code null} vengono ignorate
     */
    @Override
    public void setValue(List<TimeSlot> value){
        load(value);
    }

    /** Una fascia da disegnare, con la sua posizione nel gruppo di fasce sovrapposte */
    private static class PlacedSlot{
        /** Posizione della fascia nella lista che si sta disegnando */
        private final int slotIndex;
        private final TimeSlot slot;
        /** Posizione orizzontale nel gruppo: 0 è la più a sinistra */
        private int indexInGroup;
        /** Numero di posizioni del gruppo, che si dividono la larghezza della colonna */
        private int groupSize;

        private PlacedSlot(int slotIndex, TimeSlot slot){
            this.slotIndex = slotIndex;
            this.slot = slot;
        }
    }
}
