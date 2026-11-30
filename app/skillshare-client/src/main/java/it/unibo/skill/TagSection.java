package it.unibo.skill;

import com.google.gwt.core.client.GWT;
import com.google.gwt.event.dom.client.ContextMenuEvent;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.user.client.ui.*;
import it.unibo.App;
import it.unibo.AppCallback;
import it.unibo.notice.ErrorMessages;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Sezione di inserimento dei tag
 * <p>
 * L'utente scrive un tag e lo conferma premendo {@code Invio} o cliccando su un suggerimento del catalogo
 * ({@link TagService#suggest(String, List)}).
 * </p>
 * <p>
 * Il valore del widget è la lista dei tag presenti nella sezione; {@link ValueChangeEvent} viene lanciato a ogni
 * aggiunta o rimozione di un tag. {@link com.google.gwt.user.client.ui.SuggestBox}
 * </p>
 * @implNote I tag della sezione sono mostrati come chip rimovibili.
 */
public class TagSection extends TagField {
    private static final String DUPLICATE_ERROR = "Tag già presente";
    private static final String NOT_EXISTING_ERROR = "Scegli uno dei tag esistenti";

    private final TagSuggester suggester;
    private final boolean onlyExistingTags;
    private final List<Tag> tags = new ArrayList<>();

    private final SuggestBox.DefaultSuggestionDisplay suggestionDisplay = new SuggestBox.DefaultSuggestionDisplay();
    private final SuggestBox input;
    private final Label errorLabel = new Label();

    /**
     * Numero dell'ultima richiesta di suggerimenti: le risposte meno recenti vengono scartate.
     */
    private int lastSuggestRequest = 0;
    /**
     * {@code true} mentre una conferma attende la risposta del server.
     */
    private boolean confirming = false;

    /** Callback utilizzato per la richiesta di rimozione del tag */
    private Consumer<Tag> onRemoveRequested;

    /**
     * Costruisce una sezione vuota.
     * @param onlyExistingTags {@code true} per ammettere solo tag già registrati nella piattaforma,
     *                         <br> {@code false} per ammettere anche nuovi tag
     */
    public TagSection(boolean onlyExistingTags) {
        this(onlyExistingTags, GWT.<TagServiceAsync>create(TagService.class)::suggest);
    }

    public TagSection(boolean onlyExistingTags, TagSuggester suggester) {
        this.onlyExistingTags = onlyExistingTags;
        this.suggester = suggester;

        input = new SuggestBox(new TagOracle(), new TextBox(), suggestionDisplay);

        // Da qui continua il codice già presente nel costruttore.

        // "Invio" non deve automaticamente confermare il primo suggerimento
        input.setAutoSelectEnabled(false);

        input.getValueBox().addKeyDownHandler(event -> {
            if (event.getNativeKeyCode() == KeyCodes.KEY_ENTER) {
                confirm(input.getText());
            }
        });
        input.getValueBox().addKeyUpHandler(event -> {
            if (event.getNativeKeyCode() != KeyCodes.KEY_ENTER) {
                errorLabel.setText("");
            }
        });
        input.addSelectionHandler(event -> confirm(event.getSelectedItem().getReplacementString()));
        errorLabel.setStyleName("tag-section-error");

        FlowPanel root = new FlowPanel();
        root.add(chips);
        root.add(input);
        root.add(errorLabel);
        initWidget(root);
    }

    /**
     * Imposta il testo suggerito nel campo di inserimento.
     * @param placeholder testo da visualizzare quando il campo è vuoto
     */
    public void setPlaceholder(String placeholder) {
        input.getValueBox().getElement().setPropertyString("placeholder", placeholder);
    }

    public void setOnRemoveRequested(Consumer<Tag> handler) {
        this.onRemoveRequested = handler;
    }

    /** Porta il focus sul campo di inserimento dei tag. */
    public void focus() {
        input.setFocus(true);
    }

    /**
     * Indica se è in corso la conferma di un tag tramite RPC.
     */
    public boolean isConfirming() {
        return confirming;
    }

    /**
     * Imposta i tag selezionati nella sezione.
     * @param newTags    tag da impostare, oppure {@code null} per svuotare la sezione
     * @param fireEvents {@code true} per notificare la modifica
     */
    @Override
    public void setValue(List<Tag> newTags, boolean fireEvents) {
        tags.clear();

        if (newTags != null) {
            tags.addAll(newTags);
        }

        lastSuggestRequest++;
        input.setText("");
        suggestionDisplay.hideSuggestions();
        errorLabel.setText("");

        render();

        if (fireEvents) {
            fireValueChange();
        }
    }

    /**
     * Restituisce i tag presenti nella sezione.
     * @return una copia della lista dei tag
     */
    @Override
    public List<Tag> getValue() {
        return new ArrayList<>(tags); // Implementazione di List<> serializzabile da GWT
    }

    /**
     * Processo di Conferma del tag scritto nella sezione:
     * <p>
     * Il testo viene validato, normalizzato e confrontato con i tag già presenti nella sezione. Viene aggiunto se non è
     * già presente e se esiste nel catalogo (se richiesto).
     * </p>
     */
    private void confirm(String text) {
        if (confirming) {
            return;
        }
        TagError error = TagValidator.validate(text);
        if (error != null) {
            errorLabel.setText(error.getMessage());
            return;
        }
        String name = TagValidator.normalize(text);
        if (isInSection(name)) {
            errorLabel.setText(DUPLICATE_ERROR);
            return;
        }

        confirming = true;
        final int requestNavigationId = App.getNavigationRequest();

        suggester.suggest(name, getValue(), new AppCallback<>() {
            @Override
            protected void onError(Throwable caught) {
                confirming = false;
                errorLabel.setText(ErrorMessages.GENERIC_ERROR);
            }

            @Override
            public void onSuccess(List<Tag> suggestions) {
                if (requestNavigationId != App.getNavigationRequest()) {
                    confirming = false;
                    return;
                }
                confirming = false;
                Tag existing = TagValidator.findEquivalent(suggestions, name);
                if (existing != null) {
                    add(existing);
                } else if (onlyExistingTags) {
                    errorLabel.setText(NOT_EXISTING_ERROR);
                } else {
                    add(new Tag(name));
                }
            }
        });
    }

    private boolean isInSection(String name) {
        return TagValidator.findEquivalent(tags, name) != null;
    }

    /** Aggiunge un tag alla sezione, senza validazione. */
    private void add(Tag tag) {
        if (isInSection(tag.getName())) {
            return;
        }

        tags.add(tag);
        lastSuggestRequest++;
        input.setText("");
        suggestionDisplay.hideSuggestions();
        errorLabel.setText("");
        render();
        input.setFocus(true);
        fireValueChange();
    }

    public void remove(Tag tag) {
        tags.remove(tag);
        errorLabel.setText("");
        render();
        fireValueChange();
    }

    private void requestRemoval(Tag tag) {
        if (onRemoveRequested != null) {
            onRemoveRequested.accept(tag);
        }
    }

    /**
     * Mostra il contextMenu per la possibilita' di eliminare la tag
     * @param tag il tag che viene cliccato
     * @param x   coordinato del click
     * @param y   coordinato del click
     */
    private void showContextMenu(Tag tag, int x, int y) {
        PopupPanel menu = new PopupPanel(true);
        Button removeButton = new Button("Rimuovi tag");
        removeButton.addClickHandler(event -> {
            menu.hide();
            requestRemoval(tag);
        });
        menu.add(removeButton);
        menu.setPopupPosition(x, y);
        menu.show();
    }

    /** Aggiorna la visualizzazione dei tag nella sezione. */
    private void render() {
        chips.clear();
        for (Tag tag : tags) {
            InlineLabel name = new InlineLabel(tag.getName());
            Button removeButton = new Button("×");
            removeButton.setStyleName("tag-chip-remove");
            removeButton.setTitle("Rimuovi " + tag.getName());
            removeButton.addClickHandler(event -> requestRemoval(tag));
            FlowPanel chip = new FlowPanel();
            chip.setStyleName("tag-chip");
            chip.add(name);
            chip.add(removeButton);
            chip.addDomHandler(event -> {
                event.preventDefault();
                showContextMenu(tag, event.getNativeEvent().getClientX(), event.getNativeEvent().getClientY());
            }, ContextMenuEvent.getType());
            chips.add(chip);
        }
    }

    /** Suggerimento che mostra e inserisce nel campo il nome del tag. */
    private static class TagSuggestion implements SuggestOracle.Suggestion {
        private final String name;

        TagSuggestion(Tag tag) {
            this.name = tag.getName();
        }

        @Override
        public String getDisplayString() {
            return name;
        }

        @Override
        public String getReplacementString() {
            return name;
        }
    }

    /** Fornisce a {@link SuggestBox} i suggerimenti del catalog, escludendo i tag già presenti nella sezione. */
    private class TagOracle extends SuggestOracle {
        /** {@code true} dopo un errore già segnalato: i successivi si scartano finché una risposta non riesce. */
        private boolean failureReported;

        @Override
        public void requestSuggestions(Request request, Callback callback) {

            int requestNumber = ++lastSuggestRequest;
            final int requestNavigationId = App.getNavigationRequest();
            suggester.suggest(request.getQuery(), getValue(), new AppCallback<>() {

                /**
                 * Oltre alla pagina lasciata, scarta le risposte a suggerimenti già superati da uno più recente e,
                 * dopo un errore già segnalato, quelle che falliscono di seguito: se l'utente annulla la conferma di
                 * abbandono, una finestra per ogni risposta fallita la riaprirebbe a ogni carattere scritto.
                 */
                @Override
                protected boolean isOutdated() {
                    return super.isOutdated() || requestNumber != lastSuggestRequest || failureReported;
                }

                @Override
                protected void onError(Throwable caught) {
                    failureReported = true;
                    errorLabel.setText(ErrorMessages.GENERIC_ERROR);
                }

                @Override
                public void onSuccess(List<Tag> suggestedTags) {
                    failureReported = false;
                    if (requestNavigationId != App.getNavigationRequest()) {
                        return;
                    }
                    if (requestNumber != lastSuggestRequest) {
                        return;
                    }
                    List<Suggestion> suggestions = new ArrayList<>();
                    for (Tag tag : suggestedTags) {
                        suggestions.add(new TagSuggestion(tag));
                    }
                    callback.onSuggestionsReady(request, new Response(suggestions));
                }
            });
        }
    }
}
