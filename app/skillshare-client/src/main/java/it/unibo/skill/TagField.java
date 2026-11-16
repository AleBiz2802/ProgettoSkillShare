package it.unibo.skill;

import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.event.logical.shared.ValueChangeHandler;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.HasValue;

import java.util.Collection;
import java.util.List;

/**
 * Componente base dei widget con una lista di {@link Tag} mostrata come chip: <br>
 * {@link TagSection} (inserimento) e {@link TagPicker} (selezione).
 * <p>
 * Le sottoclassi stabiliscono cosa rappresenta il valore e quando cambia, con
 * {@link #getValue()} e {@link HasValue#setValue(Object, boolean)}, e chiamano {@link #fireValueChange()} a ogni modifica.
 * </p>
 */
public abstract class TagField extends Composite implements HasValue<List<Tag>>{
    static {
        StyleInjector.inject(TagResources.INSTANCE.css().getText());
    }
    /** Contenitore dei chip: la sottoclasse lo inserisce nel proprio widget. */
    protected final FlowPanel chips = new FlowPanel();

    /**
     * Imposta il valore del widget
     * @param tags il nuovo valore; {@code null} equivale a nessun tag
     * @implNote non lancia {@link ValueChangeEvent}
     * @see HasValue#setValue(Object, boolean)
     */
    @Override
    public void setValue(List<Tag> tags){
        setValue(tags, false);
    }

    /**
     * Registra un handler
     * @param handler l'handler da registrare
     * @return la registrazione dell'handler
     */
    @Override
    public HandlerRegistration addValueChangeHandler(ValueChangeHandler<List<Tag>> handler){
        return addHandler(handler, ValueChangeEvent.getType());
    }

    /** Notifica agli handler registrati il valore attuale. */
    protected void fireValueChange(){
        ValueChangeEvent.fire(this, getValue());
    }

    /**
     * Cerca tra i tag indicati quello equivalente al nome dato, secondo {@link TagValidator#areEquivalent(String, String)}.
     * @param candidates i tag tra cui cercare; i tag senza nome vengono ignorati
     * @param name       il nome del tag da cercare, non {@code null}
     * @return il tag equivalente a {@code name}, o <br> {@code null} se non ce ne sono
     */
    protected static Tag findEquivalent(Collection<Tag> candidates, String name){
        for (Tag candidate : candidates)
            if (candidate != null && candidate.getName() != null && TagValidator.areEquivalent(candidate.getName(), name))
                return candidate;
        return null;

        // return candidates.stream().filter(candidate -> TagValidator.areEquivalent(candidate.getName(), name)).findFirst().orElse(null);
    }
}
