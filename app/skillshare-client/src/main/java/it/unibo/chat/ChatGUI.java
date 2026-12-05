package it.unibo.chat;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.ui.AcceptsOneWidget;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.FlowPanel;
import it.unibo.App;
import it.unibo.AppCallback;
import it.unibo.adv.Advert;
import it.unibo.notice.*;
import it.unibo.profile.User;
import it.unibo.routing.Page;
import it.unibo.routing.Route;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pagina <i>Chat</i>: a sinistra l'elenco delle chat ({@link ChatList}) e, accanto, la chat aperta.
 * <p>
 * Il parametro di {@link Route#CHAT} è facoltativo e si compone con {@link #parameter(String, String)}: lo username
 * dell'altro utente e, facoltativo, l'ID dell'annuncio da selezionare.
 * </p>
 * <ul>
 *     <li>Senza parametro, un {@link SuccessBox} indica che si può scegliere una chat, e entra animato.</li>
 *     <li>Con l'ID dell'annuncio mostra l'annuncio selezionato nella sua scheda; senza ID mostra la scheda
 *     <i>Imparo</i> e nessun annuncio selezionato; con un ID che non è tra gli annunci della chat mostra un
 *     {@link ErrorBox} floating e nessun annuncio selezionato.</li>
 *     <li>Se la chat non si carica (ad esempio {@link ChatError#CHAT_NOT_AVAILABLE}) mostra un {@code ErrorBox}
 *     floating.</li>
 * </ul>
 * <p>
 * A sinistra della chat aperta c'è l'area dei messaggi ({@link MessagesPanel}), che riceve i messaggi nuovi da
 * {@link ChatUpdates} finché la pagina è agganciata al documento.
 * </p>
 */
public class ChatGUI implements Page {
    private static final String PARAMETER_SEPARATOR = "/";
    private static final String CHOOSE_CHAT_TEXT = "Scegli una chat dall'elenco per vederne le richieste.";
    private static final String ADVERT_NOT_IN_CHAT_TEXT = "L'annuncio non è tra quelli di questa chat";

    static {
        StyleInjector.inject(ChatResources.INSTANCE.css().getText());
    }

    private final ChatServiceAsync service = GWT.create(ChatService.class);
    private final String counterpart;
    private final String advertId;
    private final String currentUsername;
    private final FlowPanel chatArea = new FlowPanel();
    private final FlowPanel side = new FlowPanel();
    private final Button learningTab = createTab("Imparo", true);
    private final Button teachingTab = createTab("Insegno", false);
    private final FlowPanel advertList = new FlowPanel();
    private final FlowPanel detail = new FlowPanel();
    /** Pulsanti degli annunci della scheda mostrata, per ID dell'annuncio */
    private final Map<String,Button> advertItems = new LinkedHashMap<>();
    /** Riceve gli aggiornamenti da {@link ChatUpdates}: i messaggi nuovi vanno all'area dei messaggi */
    private final ChatUpdateObserver updateObserver = this::onUpdate;
    private MessagesPanel messagesPanel;
    private ChatContent content;
    private boolean chatShown;
    private boolean learningSelected = true;
    private String selectedAdvertId;

    /**
     * Costruisce la pagina.
     * @param user      utente autenticato, di cui i messaggi si mostrano a destra
     * @param parameter parametro della rotta composto da {@link #parameter(String, String)}, {@code null} per nessuna
     *                  chat
     */
    public ChatGUI(User user, String parameter) {
        currentUsername = user.getUsername();
        String otherUsername = null;
        String selectedId = null;

        if (parameter != null) {
            int separator = parameter.indexOf(PARAMETER_SEPARATOR);
            otherUsername = separator < 0 ? parameter : parameter.substring(0, separator);
            selectedId = separator < 0 ? null : parameter.substring(separator + 1);
        }
        counterpart = otherUsername == null || otherUsername.isEmpty() ? null : otherUsername;
        advertId = counterpart == null || selectedId == null || selectedId.isEmpty() ? null : selectedId;

        chatArea.setStyleName("chat-open");
        side.setStyleName("chat-side");
        advertList.setStyleName("chat-adverts");
        detail.setStyleName("chat-detail");
    }

    /**
     * Compone il parametro di {@link Route#CHAT}, da passare a {@link App#navigate(Route, String)}.
     * @param username username dell'altro utente della chat
     * @param advertId ID dell'annuncio da selezionare, {@code null} per nessuno
     * @return lo username, seguito da {@code /} e dall'ID se c'è; il costruttore lo legge
     */
    public static String parameter(String username, String advertId) {
        return advertId == null || advertId.isEmpty() ? username : username + PARAMETER_SEPARATOR + advertId;
    }

    /** Mostra il fallimento di un'operazione in un riquadro flottante */
    static void showFailure(Throwable caught) {
        showError(caught instanceof ChatException exception && exception.getError() != null
                ? exception.getError().getMessage()
                : ErrorMessages.GENERIC_ERROR
        );
    }

    private static void showError(String message) {
        new FloatingNotice(new ErrorBox(message)).setShown(true);
    }

    /** @return la voce dell'annuncio con l'ID indicato; {@code null} se non c'è o se l'ID è {@code null} */
    private static AdvertRequests find(List<AdvertRequests> entries, String id) {
        if (id == null) {
            return null;
        }
        for (AdvertRequests entry : entries) {
            if (id.equals(entry.getAdvert().getId())) {
                return entry;
            }
        }
        return null;
    }

    /**
     * {@inheritDoc}
     * @implNote Quando la pagina viene staccata dal documento (cambio di pagina in {@code PageHost}) toglie
     * l'osservatore da {@link ChatUpdates}, che senza osservatori non richiama il server, e chiude la chat aperta.
     */
    @Override
    public void show(AcceptsOneWidget container) {
        FlowPanel page = new FlowPanel();
        page.setStyleName("chat-page");
        page.addAttachHandler(event -> {
            if (!event.isAttached()) {
                ChatUpdates.INSTANCE.detach(updateObserver);
                if (chatShown) {
                    ChatUpdates.INSTANCE.setOpenChat(null);
                }
            }
        }); // Prepara il distacco dall'observer al momento della rimozione della pagina dal documento

        page.add(new ChatList(counterpart, this::showChooseChat));
        chatArea.clear();
        page.add(chatArea);
        container.setWidget(page);

        if (counterpart != null) {
            load();
        }
    }

    /**
     * Invita a scegliere una chat, se nessuna è aperta.
     * @implNote Si chiama a chat caricate: senza chat l'invito non ha senso, e l'elenco mostra già il suo avviso.
     */
    private void showChooseChat() {
        if (counterpart != null) {
            return;
        }
        InlineNotice chooseChat = new InlineNotice(new SuccessBox(CHOOSE_CHAT_TEXT));
        chatArea.add(chooseChat);
        chooseChat.setShown(true); // a riquadro agganciato alla pagina: entra animato
    }

    /**
     * Rilegge la chat dal server, mantenendo la scheda e l'annuncio selezionati.
     * <p>Senza una chat aperta non fa nulla.</p>
     */
    public void reload() {
        if (counterpart != null) {
            load();
        }
    }

    /**
     * Legge la chat dal server.
     * @implNote La prima lettura apre la chat e applica l'annuncio del parametro; le successive aggiornano solo schede
     * e riquadri.
     */
    private void load() {
        service.getChat(counterpart, new AppCallback<>() {
            @Override
            public void onSuccess(ChatContent loaded) {
                if (isOutdated()) {
                    return;
                }
                content = loaded;
                if (chatShown) {
                    renderAdverts();
                    renderDetail();
                } else {
                    selectInitialAdvert();
                    showChat();
                }
            }

            @Override
            protected void onError(Throwable caught) {
                if (!chatShown) {
                    chatArea.clear();
                }
                showFailure(caught);
            }
        });
    }

    /**
     * Sceglie scheda e annuncio selezionati all'apertura, secondo l'ID del parametro.
     * @implNote Con un ID che non è tra gli annunci della chat mostra l'errore e lascia la scheda <i>Imparo</i>, senza
     * annuncio selezionato.
     */
    private void selectInitialAdvert() {
        learningSelected = true;
        selectedAdvertId = null;
        if (advertId == null) {
            return;
        }
        if (find(content.getLearning(), advertId) != null) {
            selectedAdvertId = advertId;
        } else if (find(content.getTeaching(), advertId) != null) {
            learningSelected = false;
            selectedAdvertId = advertId;
        } else {
            showError(ADVERT_NOT_IN_CHAT_TEXT);
        }
    }

    /** Mostra la chat aperta: i messaggi a sinistra e le schede a destra, a metà della pagina ciascuno. */
    private void showChat() {
        chatArea.clear();
        messagesPanel = new MessagesPanel(currentUsername, counterpart);
        FlowPanel tabs = new FlowPanel();
        tabs.setStyleName("chat-tabs");
        tabs.getElement().setAttribute("role", "tablist");
        tabs.add(learningTab);
        tabs.add(teachingTab);
        side.add(tabs);
        side.add(advertList);
        side.add(detail);

        FlowPanel body = new FlowPanel();
        body.setStyleName("chat-open-body");
        body.add(messagesPanel);
        body.add(side);
        chatArea.add(body);

        chatShown = true;
        renderTabs();
        renderAdverts();
        renderDetail();

        markRead();
        ChatUpdates.INSTANCE.setOpenChat(counterpart);
        ChatUpdates.INSTANCE.attach(updateObserver);
    }

    /**
     * Aggiunge i messaggi nuovi; <br> se c'è un messaggio dell'altro utente segna la chat come letta.
     * @implNote I messaggi scritti dall'utente stesso, che tornano con l'aggiornamento, non cambiano lo stato di
     * lettura: segnarli sarebbe una chiamata inutile, che avvia un altro giro di aggiornamenti.
     */
    private void onUpdate(ChatUpdate update) {
        messagesPanel.addMessages(update.getMessages());
        if (hasMessageFromCounterpart(update)) {
            markRead();
        }
    }

    /** @return {@code true} se l'aggiornamento contiene almeno un messaggio scritto dall'altro utente della chat */
    private boolean hasMessageFromCounterpart(ChatUpdate update) {
        for (ChatMessage message : update.getMessages()) {
            if (counterpart.equals(message.getSenderUsername())) {
                return true;
            }
        }
        return false;
    }

    /** Segna la chat aperta come letta. */
    private void markRead() {
        service.markRead(counterpart, new AppCallback<>() {
            @Override
            public void onSuccess(Void result) {
                // Nulla da mostrare
            }

            @Override
            protected void onError(Throwable caught) {
                // Nessuna segnalazione per un'operazione in background
            }
        });
    }

    private Button createTab(String text, boolean learning) {
        Button tab = new Button(text);
        tab.setStyleName("chat-tab");
        tab.getElement().setAttribute("role", "tab");
        tab.addClickHandler(event -> selectTab(learning));
        return tab;
    }

    /** Passa alla scheda indicata, con il suo elenco di annunci. */
    private void selectTab(boolean learning) {
        if (learningSelected == learning) {
            return;
        }
        learningSelected = learning;
        renderTabs();
        renderAdverts();
        renderDetail();
    }

    /** Evidenzia la scheda selezionata. */
    private void renderTabs() {
        learningTab.setStyleName("chat-tab-selected", learningSelected);
        teachingTab.setStyleName("chat-tab-selected", !learningSelected);
    }

    /** @return gli annunci della scheda selezionata */
    private List<AdvertRequests> currentEntries() {
        return learningSelected ? content.getLearning() : content.getTeaching();
    }

    /** Mostra l'elenco degli annunci della scheda selezionata, o l'avviso se non ne ha. */
    private void renderAdverts() {
        advertList.clear();
        advertItems.clear();
        List<AdvertRequests> entries = currentEntries();
        if (entries.isEmpty()) {
            advertList.add(createEmptyTab());
            return;
        }
        for (AdvertRequests entry : entries) {
            Advert advert = entry.getAdvert();
            Button item = new Button(advert.getTitle());
            item.setStyleName("chat-advert");
            item.addClickHandler(event -> selectAdvert(advert.getId()));
            advertItems.put(advert.getId(), item);
            advertList.add(item);
        }
        markSelectedAdvert();
    }

    /** Avviso della scheda senza annunci, con l'azione verso il profilo dell'altro utente. */
    private WarningBox createEmptyTab() {
        String otherUsername = content.getUsername();
        WarningBox empty = new WarningBox(learningSelected
                ? "Non hai richieste per gli annunci di " + otherUsername
                : otherUsername + " non ha richieste per i tuoi annunci");
        empty.addAction("Vai al profilo", () -> App.navigate(Route.VIEW_AUTHOR, otherUsername));
        return empty;
    }

    /** Seleziona un annuncio della scheda e ne mostra i riquadri. */
    private void selectAdvert(String id) {
        selectedAdvertId = id;
        markSelectedAdvert();
        renderDetail();
    }

    /** Evidenzia l'annuncio selezionato nell'elenco. */
    private void markSelectedAdvert() {
        for (Map.Entry<String,Button> item : advertItems.entrySet()) {
            boolean selected = item.getKey().equals(selectedAdvertId);
            item.getValue().setStyleName("chat-advert-selected", selected);
        }
    }

    /** Mostra i riquadri <i>Annuncio</i> e <i>Richieste</i> dell'annuncio selezionato, nessuno se non ce n'è. */
    private void renderDetail() {
        detail.clear();
        AdvertRequests selected = find(currentEntries(), selectedAdvertId);
        if (selected == null) {
            return;
        }
        detail.add(new AdvertPanel(selected.getAdvert(), !learningSelected));
        detail.add(new RequestsPanel(selected));
    }
}
