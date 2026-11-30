package it.unibo.skill;

import com.google.gwt.core.client.GWT;
import com.google.gwt.event.dom.client.ContextMenuEvent;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;
import it.unibo.App;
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

    private final TagServiceAsync tagService = GWT.create(TagService.class);
    private final boolean onlyExistingTags;
    private final boolean localCatalogMode;
    private final List<Tag> localCatalog = new ArrayList<>();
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
        this(onlyExistingTags, false);
    }

    public TagSection(boolean onlyExistingTags, boolean localCatalogMode) {
        this.onlyExistingTags = onlyExistingTags;
        this.localCatalogMode = localCatalogMode;

        input = new SuggestBox(new TagOracle(), new TextBox(), suggestionDisplay);
        // "Invio" non deve automaticamente confermare il primo suggerimento
        input.setAutoSelectEnabled(false);
        if (localCatalogMode) {
            input.getValueBox().getElement().setPropertyString("placeholder", "Cerca una competenza...");
        }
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
     * Imposta il catalogo disponibile nella modalità locale. Conserva soltanto i tag selezionati ancora presenti nel
     * catalogo.
     */
    public void setCatalog(List<Tag> catalog) {
        if (!localCatalogMode) {
            throw new IllegalStateException("Il catalogo locale non è abilitato");
        }

        localCatalog.clear();

        if (catalog != null) {
            for (Tag tag : catalog) {
                if (tag != null && tag.getName() != null && TagValidator.key(tag.getName()) != null) {

                    if (TagValidator.findEquivalent(localCatalog, tag.getName()) == null) {
                        localCatalog.add(tag);
                    }
                }
            }
        }

        // Mantiene le selezioni soltanto se ancora presenti nel catalogo.
        List<Tag> validTags = new ArrayList<>();

        for (Tag selected : tags) {
            Tag equivalent = TagValidator.findEquivalent(localCatalog, selected.getName());

            if (equivalent != null && TagValidator.findEquivalent(validTags, equivalent.getName()) == null) {
                validTags.add(equivalent);
            }
        }

        setValue(validTags, false);
    }

    /**
     * Inserisce i tag nella sezione
     * @param newTags i tag da impostare, oppure {@code null} per svuotare la sezione
     * @param fireEvents {@code true} per lanciare {@link ValueChangeEvent}
     */
    @Override
    public void setValue(List<Tag> newTags, boolean fireEvents) {
        this.tags.clear();

        if (newTags != null) {
            for (Tag tag : newTags) {
                if (tag == null || tag.getName() == null) {
                    continue;
                }

                Tag accepted = tag;

                if (localCatalogMode) {
                    accepted = TagValidator.findEquivalent(localCatalog, tag.getName());

                    if (accepted == null) {
                        continue;
                    }
                }

                // Evita duplicati nella modalità locale.
                if (localCatalogMode && TagValidator.findEquivalent(this.tags, accepted.getName()) != null) {
                    continue;
                }

                this.tags.add(accepted);
            }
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

        /** Nella modalità locale confermiamo il tag direttamente dal catalogo, senza effettuare richieste RPC. */
        if (localCatalogMode) {
            Tag existing = TagValidator.findEquivalent(localCatalog, name);

            if (existing != null) {
                add(existing);
            } else {
                errorLabel.setText(NOT_EXISTING_ERROR);
            }

            return;
        }

        confirming = true;
        final int requestNavigationId = App.getNavigationRequest();

        tagService.suggest(name, getValue(), new AsyncCallback<>() {
            @Override
            public void onFailure(Throwable caught) {
                if (requestNavigationId != App.getNavigationRequest()) {
                    confirming = false;
                    return;
                }
                confirming = false;
                if (App.redirectIfSessionExpired(caught)) {
                    return;
                }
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

        @Override
        public void requestSuggestions(Request request, Callback callback) {
            if (localCatalogMode) {
                String query = TagValidator.key(request.getQuery());
                List<Suggestion> suggestions = new ArrayList<>();

                if (query != null && !query.isEmpty()) {
                    for (Tag tag : localCatalog) {
                        String tagKey = TagValidator.key(tag.getName());

                        if (tagKey.contains(query) && !isInSection(tag.getName())) {
                            suggestions.add(new TagSuggestion(tag));
                        }

                        // Manteniamo il limite di nove suggerimenti.
                        if (suggestions.size() >= 9) {
                            break;
                        }
                    }
                }

                callback.onSuggestionsReady(request, new Response(suggestions));
                return;
            }
            int requestNumber = ++lastSuggestRequest;
            final int requestNavigationId = App.getNavigationRequest();
            tagService.suggest(request.getQuery(), getValue(), new AsyncCallback<>() {

                @Override
                public void onFailure(Throwable caught) {
                    if (requestNavigationId != App.getNavigationRequest()) {
                        return;
                    }
                    if (requestNumber != lastSuggestRequest) {
                        return;
                    }
                    if (App.redirectIfSessionExpired(caught)) {
                        return;
                    }
                    errorLabel.setText(ErrorMessages.GENERIC_ERROR);
                }

                @Override
                public void onSuccess(List<Tag> suggestedTags) {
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
