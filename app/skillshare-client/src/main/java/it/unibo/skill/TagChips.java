package it.unibo.skill;

import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.user.client.ui.InlineLabel;

import java.util.ArrayList;
import java.util.List;

/**
 * Elenco di sola lettura di {@link Tag}, mostrati come chip senza pulsante di rimozione.
 * <p> Il valore del widget è la lista dei tag mostrati; </p>
 * @implNote {@link ValueChangeEvent} viene lanciato
 * solo se {@link #setValue(List, boolean)} è chiamato con {@code fireEvents} a <b>true</b>.
 */
public class TagChips extends TagField{
    private List<Tag> tags = new ArrayList<>();

    /** Costruisce un elenco senza tag. */
    public TagChips(){
        initWidget(chips);
    }

    /**
     * Costruisce un elenco che mostra i tag indicati.
     * @param tags i tag da mostrare; {@code null} equivale a nessun tag
     */
    public TagChips(List<Tag> tags){
        this();
        setValue(tags);
    }

    /**
     * Restituisce i tag mostrati.
     * @return una nuova lista con i tag mostrati
     */
    @Override
    public List<Tag> getValue(){
        return new ArrayList<>(tags);
    }

    /**
     * Sostituisce i tag mostrati.
     * @param value      i nuovi tag; {@code null} equivale a nessun tag
     * @param fireEvents {@code true} per lanciare {@link ValueChangeEvent}
     */
    @Override
    public void setValue(List<Tag> value, boolean fireEvents){
        tags = value == null ? new ArrayList<>() : new ArrayList<>(value);
        chips.clear();
        for (Tag tag : tags){
            if (tag == null || tag.getName() == null) continue;
            InlineLabel chip = new InlineLabel(tag.getName());
            chip.setStyleName("tag-chip");
            chip.addStyleName("tag-chip-static");
            chips.add(chip);
        }
        if (fireEvents) fireValueChange();
    }
}