package it.unibo.skill;

import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.user.client.ui.CheckBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Sezione di selezione dei tag
 * <p>
 * L'utente sceglie, tra i tag proposti, quelli da includere: ogni tag è un chip che si attiva e si disattiva con un
 * clic, oppure con {@code Invio} o con la barra spaziatrice quando ha il focus.
 * </p>
 * <p>
 * Il valore del widget è la lista dei tag selezionati, nell'ordine in cui sono proposti; {@link ValueChangeEvent} viene
 * lanciato a ogni selezione o deselezione di un tag.
 * </p>
 */
public class TagPicker extends TagField {
    /** Tag proposti, nell'ordine in cui sono mostrati */
    private final List<Tag> options = new ArrayList<>();
    /** Una casella per ogni tag di {@link #options}, nello stesso ordine */
    private final List<CheckBox> boxes = new ArrayList<>();

    /** Costruisce una sezione senza tag proposti. */
    public TagPicker() {
        initWidget(chips);
    }

    /**
     * Costruisce una sezione che propone i tag indicati, nessuno selezionato.
     * @param options i tag da proporre; {@code null} equivale a nessun tag
     */
    public TagPicker(List<Tag> options) {
        this();
        setOptions(options);
    }

    /**
     * Sostituisce i tag proposti: <br> nessuno risulta selezionato e non viene lanciato {@link ValueChangeEvent}.
     * @param newOptions i nuovi tag da proporre
     */
    public void setOptions(List<Tag> newOptions) {
        options.clear();
        boxes.clear();
        chips.clear();
        if (newOptions == null) {
            return;
        }
        for (Tag tag : newOptions) {
            if (tag == null || tag.getName() == null) {
                continue;
            }
            CheckBox box = new CheckBox(tag.getName());
            box.setStyleName("tag-pick");
            box.setTitle(tag.getName());
            box.addValueChangeHandler(event -> fireValueChange());

            box.addKeyDownHandler(event -> {
                if (event.getNativeKeyCode() == KeyCodes.KEY_ENTER) {
                    event.preventDefault();
                    box.setValue(!box.getValue(), true);
                }
            });
            options.add(tag);
            boxes.add(box);
            chips.add(box);
        }
    }

    /**
     * Restituisce i tag selezionati.
     * @return una nuova lista con i tag selezionati, nell'ordine in cui sono proposti
     */
    @Override
    public List<Tag> getValue() {
        List<Tag> selected = new ArrayList<>();
        for (int i = 0; i < boxes.size(); i++) {
            if (boxes.get(i).getValue()) {
                selected.add(options.get(i));
            }
        }
        return selected;
    }

    /**
     * Seleziona i tag proposti equivalenti a quelli indicati e deseleziona gli altri.
     * <p>I tag indicati che non sono tra quelli proposti vengono ignorati.</p>
     * @param tags       i tag da selezionare; {@code null} equivale a nessun tag
     * @param fireEvents {@code true} per lanciare {@link ValueChangeEvent}
     */
    @Override
    public void setValue(List<Tag> tags, boolean fireEvents) {
        for (int i = 0; i < boxes.size(); i++) {
            boxes.get(i).setValue(tags != null && TagValidator.findEquivalent(tags, options.get(i).getName()) != null);
        }
        if (fireEvents) {
            fireValueChange();
        }
    }
}
