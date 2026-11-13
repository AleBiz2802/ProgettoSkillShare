package it.unibo.skill;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.event.logical.shared.ValueChangeHandler;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;
import it.unibo.App;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Sezione di inserimento dei tag
 * <p>
 * L'utente scrive un tag e lo conferma premendo {@code Invio} o cliccando su un suggerimento
 * del catalogo ({@link TagService#suggest(String, List)}).
 * </p>
 * <p>
 * Il valore del widget è la lista dei tag presenti nella sezione;
 * {@link ValueChangeEvent} viene lanciato a ogni aggiunta o rimozione di un tag.
 * {@link com.google.gwt.user.client.ui.SuggestBox}
 * </p>
 * @implNote I tag della sezione sono mostrati come chip rimovibili.
 */
public class TagSection extends Composite implements HasValue<List<Tag>>{
    private static final String GENERIC_ERROR = "Si è verificato un errore, riprova più tardi";
    private static final String DUPLICATE_ERROR = "Tag già presente";
    private static final String NOT_EXISTING_ERROR = "Scegli uno dei tag esistenti";

    static {
        StyleInjector.inject(TagResources.INSTANCE.css().getText());
    }

    private final TagServiceAsync tagService = GWT.create(TagService.class);
    private final boolean onlyExistingTags;
    private final List<Tag> tags = new ArrayList<>();

    private final FlowPanel chips = new FlowPanel();
    private final SuggestBox.DefaultSuggestionDisplay suggestionDisplay = new SuggestBox.DefaultSuggestionDisplay();
    private final SuggestBox input;
    private final Label errorLabel = new Label();

    /** Numero dell'ultima richiesta di suggerimenti: le risposte meno recenti vengono scartate. */
    private int lastSuggestRequest = 0;
    /** {@code true} mentre una conferma attende la risposta del server. */
    private boolean confirming = false;

    /**
     * Costruisce una sezione vuota.
     * @param onlyExistingTags {@code true} per ammettere solo tag già registrati nella piattaforma,
     *                         <br> {@code false} per ammettere anche nuovi tag
     */
    public TagSection(boolean onlyExistingTags){
        this.onlyExistingTags = onlyExistingTags;
        input = new SuggestBox(new TagOracle(), new TextBox(), suggestionDisplay);
        // "Invio" non deve automaticamente confermare il primo suggerimento
        input.setAutoSelectEnabled(false);
        input.getValueBox().addKeyDownHandler(event -> {
            if (event.getNativeKeyCode() == KeyCodes.KEY_ENTER)
                confirm(input.getText());
        });
        input.getValueBox().addKeyUpHandler(event -> {
            if (event.getNativeKeyCode() != KeyCodes.KEY_ENTER)
                errorLabel.setText("");
        });
        input.addSelectionHandler(
                event -> confirm(event.getSelectedItem().getReplacementString())
        );
        errorLabel.setStyleName("tag-section-error");

        FlowPanel root = new FlowPanel();
        root.add(chips);
        root.add(input);
        root.add(errorLabel);
        initWidget(root);
    }

    /**
     * Inserisce i tag nella sezione
     * @param tags       i tag iniziali del modulo
     * @param fireEvents {@code true} per lanciare {@link ValueChangeEvent}
     */
    @Override
    public void setValue(List<Tag> tags, boolean fireEvents){
        this.tags.clear();
        if (tags != null) this.tags.addAll(tags);
        lastSuggestRequest++;
        input.setText("");
        suggestionDisplay.hideSuggestions();
        errorLabel.setText("");
        render();
        if (fireEvents) fireValueChange();
    }

    /**
     * Restituisce i tag presenti nella sezione.
     * @return una copia della lista dei tag
     */
    @Override
    public List<Tag> getValue(){
        return new ArrayList<>(tags); // Implementazione di List<> serializzabile da GWT
    }

    /**
     * Riempie la sezione con i tag indicati, senza lanciare {@link ValueChangeEvent}.
     * @param tags i tag iniziali del modulo; {@code null} equivale a nessun tag
     */
    @Override
    public void setValue(List<Tag> tags){
        setValue(tags, false);
    }

    /**
     * Processo di Conferma del tag scritto nella sezione:
     * <p>
     * Il testo viene validato, normalizzato e confrontato con i tag già presenti nella sezione.
     * Viene aggiunto se non è già presente e se esiste nel catalogo (se richiesto).
     * </p>
     */
    private void confirm(String text){
        if (confirming) return;

        TagError error = TagValidator.validate(text);
        if (error != null){
            errorLabel.setText(error.getMessage());
            return;
        }
        String name = TagValidator.normalize(text);
        if (isInSection(name)){
            errorLabel.setText(DUPLICATE_ERROR);
            return;
        }
        confirming = true;
        tagService.suggest(name, getValue(), new AsyncCallback<>(){
            @Override
            public void onFailure(Throwable caught){
                confirming = false;
                if (App.redirectIfSessionExpired(caught)) return;
                errorLabel.setText(GENERIC_ERROR);
            }

            @Override
            public void onSuccess(List<Tag> suggestions){
                confirming = false;
                Tag existing = findEquivalent(suggestions, name);
                if (existing != null)
                    add(existing);
                else if (onlyExistingTags)
                    errorLabel.setText(NOT_EXISTING_ERROR);
                else add(new Tag(name));
            }
        });
    }

    /**
     * Cerca tra i tag indicati quello equivalente al nome dato, secondo {@link TagValidator#areEquivalent(String, String)}.
     * @param candidates i tag tra cui cercare
     * @param name       il nome del tag da cercare
     * @return il tag equivalente a {@code name}, o <br> {@code null} se non ce ne sono
     */
    private Tag findEquivalent(Collection<Tag> candidates, String name){
        for (Tag candidate : candidates)
            if (TagValidator.areEquivalent(candidate.getName(), name))
                return candidate;
        return null;

        // return candidates.stream().filter(candidate -> TagValidator.areEquivalent(candidate.getName(), name)).findFirst().orElse(null);
    }

    private boolean isInSection(String name){
        return findEquivalent(tags, name) != null;
    }

    /** Aggiunge un tag alla sezione, senza validazione. */
    private void add(Tag tag){
        if (isInSection(tag.getName())) return;

        tags.add(tag);
        lastSuggestRequest++;
        input.setText("");
        suggestionDisplay.hideSuggestions();
        errorLabel.setText("");
        render();
        input.setFocus(true);
        fireValueChange();
    }

    private void remove(Tag tag){
        tags.remove(tag);
        errorLabel.setText("");
        render();
        fireValueChange();
    }

    /** Aggiorna la visualizzazione dei tag nella sezione. */
    private void render(){
        chips.clear();
        for (Tag tag : tags){
            InlineLabel name = new InlineLabel(tag.getName());

            Button removeButton = new Button("×");
            removeButton.setStyleName("tag-chip-remove");
            removeButton.setTitle("Rimuovi " + tag.getName());
            removeButton.addClickHandler(event -> remove(tag));

            FlowPanel chip = new FlowPanel();
            chip.setStyleName("tag-chip");
            chip.add(name);
            chip.add(removeButton);
            chips.add(chip);
        }
    }

    private void fireValueChange(){
        ValueChangeEvent.fire(this, getValue());
    }

    /**
     * Registra un handler che verrà notificato a ogni aggiunta o rimozione di un tag.
     * @param handler l'handler da registrare
     * @return la registrazione dell'handler
     */
    @Override
    public HandlerRegistration addValueChangeHandler(ValueChangeHandler<List<Tag>> handler){
        return addHandler(handler, ValueChangeEvent.getType());
    }

    /** Suggerimento che mostra e inserisce nel campo il nome del tag. */
    private static class TagSuggestion implements SuggestOracle.Suggestion{
        private final String name;

        TagSuggestion(Tag tag){
            this.name = tag.getName();
        }
        @Override
        public String getDisplayString(){
            return name;
        }
        @Override
        public String getReplacementString(){
            return name;
        }
    }

    /** Fornisce a {@link SuggestBox} i suggerimenti del catalog, escludendo i tag già presenti nella sezione. */
    private class TagOracle extends SuggestOracle{
        @Override
        public void requestSuggestions(Request request, Callback callback){
            int requestNumber = ++lastSuggestRequest;
            tagService.suggest(request.getQuery(), getValue(), new AsyncCallback<>(){
                @Override
                public void onFailure(Throwable caught){
                    if (requestNumber != lastSuggestRequest) return;
                    if (App.redirectIfSessionExpired(caught)) return;
                    errorLabel.setText(GENERIC_ERROR);
                }

                @Override
                public void onSuccess(List<Tag> suggestedTags){
                    if (requestNumber != lastSuggestRequest) return;
                    List<Suggestion> suggestions = new ArrayList<>();
                    for (Tag tag : suggestedTags){
                        suggestions.add(new TagSuggestion(tag));
                    }
                    callback.onSuggestionsReady(request, new Response(suggestions));
                }
            });
        }
    }
}
