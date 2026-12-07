package it.unibo.chat;

import com.google.gwt.core.client.GWT;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.AcceptsOneWidget;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.FlowPanel;
import it.unibo.App;
import it.unibo.AppCallback;
import it.unibo.adv.Advert;
import it.unibo.exchange.*;
import it.unibo.notice.*;
import it.unibo.profile.User;
import it.unibo.routing.Page;
import it.unibo.routing.Route;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Pagina <i>Chat</i>: a sinistra l'elenco delle chat ({@link ChatList}) e, accanto, la chat aperta.
 * <p>
 * Il parametro di {@link Route#CHAT} è facoltativo e si compone con {@link #parameter(String, String)}: lo username
 * dell'altro utente e, facoltativamente, l'ID dell'annuncio da selezionare.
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
    private static final String REQUEST_NOT_IN_CHAT_TEXT = "La richiesta non è disponibile in questa chat";

    static {
        StyleInjector.inject(ChatResources.INSTANCE.css().getText());
    }

    private final ChatServiceAsync service = GWT.create(ChatService.class);
    private final ExchangeRequestServiceAsync exchangeService = GWT.create(ExchangeRequestService.class);
    private final User user;
    private final String counterpart;
    private final String advertId;
    private final boolean requestTargetSpecified;
    private final String currentUsername;
    private final FlowPanel chatArea = new FlowPanel();
    private final FlowPanel side = new FlowPanel();
    private final Button learningTab = createTab("Imparo", true);
    private final Button teachingTab = createTab("Insegno", false);
    private final FlowPanel advertList = new FlowPanel();
    private final FlowPanel detail = new FlowPanel();
    private final FlowPanel operationNotice = new FlowPanel();
    /** Pulsanti degli annunci della scheda mostrata, per ID dell'annuncio */
    private final Map<String,Button> advertItems = new LinkedHashMap<>();
    /** Riceve gli aggiornamenti da {@link ChatUpdates}: i messaggi nuovi vanno all'area dei messaggi */
    private final ChatUpdateObserver updateObserver = this::onUpdate;
    private MessagesPanel messagesPanel;
    private FlowPanel chatBody;
    private RequestsPanel requestsPanel;
    private RequestUpdatesPanel updatesPanel;
    private ChatContent content;
    private boolean chatShown;
    private boolean learningSelected = true;
    private String selectedAdvertId;
    private String selectedRequestId;
    private String updatesRequestId;
    private int navigationId;
    private boolean operationPending;
    private ConfirmDialog confirmDialog;
    private int loadRequest;

    /**
     * Costruisce la pagina.
     * @param user      utente autenticato, di cui i messaggi si mostrano a destra
     * @param parameter parametro della rotta composto da {@link #parameter(String, String)}, {@code null} per nessuna
     *                  chat
     */
    public ChatGUI(User user, String parameter) {
        this.user = user;
        currentUsername = user.getUsername();
        String otherUsername = null;
        String selectedId = null;
        String requestId = null;
        boolean requestSpecified = false;

        if (parameter != null) {
            String[] parts = parameter.split(PARAMETER_SEPARATOR, -1);
            otherUsername = parts[0];

            if (parts.length >= 2) {
                selectedId = parts[1];
            }
            requestSpecified = parts.length >= 3;
            if (parts.length == 3 && !parts[2].isBlank()) {
                requestId = parts[2];
            }
        }
        counterpart = otherUsername == null || otherUsername.isEmpty() ? null : otherUsername;
        advertId = counterpart == null || selectedId == null || selectedId.isEmpty() ? null : selectedId;
        requestTargetSpecified = requestSpecified;
        selectedRequestId = requestId;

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
        return parameter(username, advertId, null);
    }

    /** Compone il parametro della chat con annuncio e richiesta facoltativi. */
    public static String parameter(String username, String advertId, String requestId) {

        if (username == null || username.isEmpty() || advertId == null || advertId.isEmpty()) {
            return username;
        }

        String parameter = username + PARAMETER_SEPARATOR + advertId;

        if (requestId != null && !requestId.isBlank()) {
            parameter += PARAMETER_SEPARATOR + requestId;
        }

        return parameter;
    }

    /** Mostra il fallimento di un'operazione in un riquadro flottante */
    static void showFailure(Throwable caught) {
        showError(caught instanceof ChatException exception && exception.getError() != null ? exception.getError()
                .getMessage() : ErrorMessages.GENERIC_ERROR);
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

    /** Verifica che la richiesta appartenga all'annuncio indicato. */
    private static boolean containsRequest(AdvertRequests entry, String requestId) {
        return findRequest(entry, requestId) != null;
    }

    /**
     * @return la richiesta con l'ID indicato tra quelle dell'annuncio; {@code null} se non c'è o se uno dei due è
     * {@code null}
     */
    private static ExchangeRequest findRequest(AdvertRequests entry, String requestId) {
        if (entry == null || requestId == null) {
            return null;
        }
        for (ExchangeRequest request : entry.getAllRequests()) {
            if (requestId.equals(request.getId())) {
                return request;
            }
        }
        return null;
    }

    /** @return {@code true} se la richiesta è accettata e non è la <i>Richiesta aperta</i>: il suo scambio è concluso */
    private static boolean isConcluded(AdvertRequests entry, ExchangeRequest request) {
        ExchangeRequest open = entry.getOpenRequest();
        return request.getStatus() == ExchangeRequestStatus.ACCEPTED && (open == null || !Objects.equals(open.getId(), request.getId()));
    }

    /**
     * {@inheritDoc}
     * @implNote Quando la pagina viene staccata dal documento (cambio di pagina in {@code PageHost}) toglie
     * l'osservatore da {@link ChatUpdates}, che senza osservatori non richiama il server, e chiude la chat aperta.
     */
    @Override
    public void show(AcceptsOneWidget container) {
        navigationId = App.getNavigationRequest();

        FlowPanel page = new FlowPanel();
        page.setStyleName("chat-page");
        page.addAttachHandler(event -> {
            if (!event.isAttached()) {
                closeConfirmDialog();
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
     * Legge la chat dal server.
     * @implNote La prima lettura apre la chat e applica l'annuncio del parametro; le successive aggiornano solo schede
     * e riquadri.
     */
    private void load() {
        load(null, null);
    }

    private void load(Runnable afterLoad, Consumer<Throwable> onLoadError) {
        int currentLoad = ++loadRequest;
        service.getChat(counterpart, new AppCallback<>() {

            @Override
            public void onSuccess(ChatContent loaded) {
                if (isOutdated() || currentLoad != loadRequest) {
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
                if (afterLoad != null) {
                    afterLoad.run();
                }
            }

            @Override
            protected void onError(Throwable caught) {
                if (currentLoad != loadRequest) {
                    return;
                }
                if (onLoadError != null) {
                    onLoadError.accept(caught);
                    return;
                }
                if (!chatShown) {
                    chatArea.clear();
                }
                showFailure(caught);
            }
        });
    }

    private void reloadAfterOperation(String originAdvert, boolean originLearning, String message) {
        if (navigationId != App.getNavigationRequest() || !operationPending) {
            return;
        }
        operationNotice.clear();
        load(() -> {
            operationPending = false;
            renderDetail();

            if (message != null && isCurrentSelection(originAdvert, originLearning)) {
                showOperationNotice(message);
            }
        }, caught -> {
            operationNotice.clear();
            ErrorBox error = new ErrorBox("Impossibile aggiornare le richieste. Riprova.");
            error.addAction("Riprova", () -> reloadAfterOperation(originAdvert, originLearning, message));
            InlineNotice notice = new InlineNotice(error);
            operationNotice.add(notice);
            notice.setShown(true);
        });
    }

    /** Seleziona scheda, annuncio ed eventuale richiesta all'apertura. */
    private void selectInitialAdvert() {
        learningSelected = true;
        selectedAdvertId = null;

        if (requestTargetSpecified) {
            learningSelected = false;
            AdvertRequests entry = find(content.getTeaching(), advertId);

            if (entry == null) {
                selectedRequestId = null;
                App.replaceCurrentParameter(Route.CHAT, parameter(counterpart, null));
                showError(ADVERT_NOT_IN_CHAT_TEXT);
                return;
            }
            selectedAdvertId = advertId;
            if (!containsRequest(entry, selectedRequestId)) {
                selectedRequestId = null;
                App.replaceCurrentParameter(Route.CHAT, parameter(counterpart, selectedAdvertId));
                showError(REQUEST_NOT_IN_CHAT_TEXT);
            }
            return;
        }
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
        side.add(operationNotice);
        side.add(detail);

        chatBody = new FlowPanel();
        chatBody.setStyleName("chat-open-body");
        chatBody.add(messagesPanel);
        chatBody.add(side);
        chatArea.add(chatBody);

        chatShown = true;
        renderTabs();
        renderAdverts();
        selectUpdatesRequest();
        renderDetail(true);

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
        if (navigationId != App.getNavigationRequest() || learningSelected == learning) {
            return;
        }
        if (!operationPending) {
            operationNotice.clear();
        }
        learningSelected = learning;

        if (selectedRequestId != null) {
            selectedRequestId = null;

            if (find(currentEntries(), selectedAdvertId) == null) {
                selectedAdvertId = null;
            }

            App.replaceCurrentParameter(Route.CHAT, parameter(counterpart, selectedAdvertId));
        }
        renderTabs();
        renderAdverts();
        selectUpdatesRequest();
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
        WarningBox empty = new WarningBox(learningSelected ? "Non hai richieste per gli annunci di " + otherUsername : otherUsername + " non ha richieste per i tuoi annunci");
        empty.addAction("Vai al profilo", () -> App.navigate(Route.VIEW_AUTHOR, otherUsername));
        return empty;
    }

    /** Seleziona un annuncio della scheda e ne mostra i riquadri. */
    private void selectAdvert(String id) {
        if (navigationId != App.getNavigationRequest()) {
            return;
        }
        if (!operationPending) {
            operationNotice.clear();
        }
        selectedRequestId = null;
        selectedAdvertId = id;
        App.replaceCurrentParameter(Route.CHAT, parameter(counterpart, selectedAdvertId));

        markSelectedAdvert();
        selectUpdatesRequest();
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
        renderDetail(false);
    }

    private void renderDetail(boolean scrollToSelection) {
        closeConfirmDialog();
        detail.clear();
        requestsPanel = null;
        AdvertRequests selected = find(currentEntries(), selectedAdvertId);

        if (selectedRequestId != null && !containsRequest(selected, selectedRequestId)) {
            selectedRequestId = null;
            if (selected == null) {
                selectedAdvertId = null;
                markSelectedAdvert();
            }
            App.replaceCurrentParameter(Route.CHAT, parameter(counterpart, selectedAdvertId));
            showError(REQUEST_NOT_IN_CHAT_TEXT);
        }
        if (selected == null) {
            renderUpdates(null);
            return;
        }
        detail.add(new AdvertPanel(selected.getAdvert(), !learningSelected));
        RequestsPanel panel = new RequestsPanel(selected, learningSelected, user, updatesRequestId, this::selectUpdates, operationPending, this::acceptRequest, this::rejectRequest, this::retreatRequest);
        requestsPanel = panel;
        detail.add(panel);
        renderUpdates(selected);

        if (scrollToSelection && selectedRequestId != null) {
            String requestId = selectedRequestId;
            Scheduler.get().scheduleDeferred(() -> {
                if (navigationId == App.getNavigationRequest() && requestId.equals(selectedRequestId) && panel.isAttached()) {
                    panel.scrollToSelectedRequest();
                }
            });
        }
    }

    /**
     * Sceglie la richiesta di cui mostrare gli aggiornamenti: quella indicata dalla navigazione, se c'è, altrimenti la
     * <i>Richiesta aperta</i> dell'annuncio selezionato.
     */
    private void selectUpdatesRequest() {
        if (selectedRequestId != null) {
            updatesRequestId = selectedRequestId;
            return;
        }
        AdvertRequests selected = find(currentEntries(), selectedAdvertId);
        ExchangeRequest open = selected == null ? null : selected.getOpenRequest();
        updatesRequestId = open == null ? null : open.getId();
    }

    /** Mostra gli aggiornamenti della richiesta che l'utente ha selezionato nelle schede. */
    private void selectUpdates(ExchangeRequest request) {
        if (navigationId != App.getNavigationRequest() || content == null) {
            return;
        }
        updatesRequestId = request.getId();
        renderUpdates(find(currentEntries(), selectedAdvertId));
    }

    /** Chiude il riquadro degli aggiornamenti */
    private void closeUpdates() {
        updatesRequestId = null;
        if (requestsPanel != null) {
            requestsPanel.clearSelection();
        }
        renderUpdates(null);
    }

    /**
     * Mostra gli aggiornamenti della richiesta di {@link #updatesRequestId}; senza, la pagina torna a due colonne.
     * @param entry l'annuncio selezionato, {@code null} se non ce n'è
     */
    private void renderUpdates(AdvertRequests entry) {
        if (updatesPanel != null) {
            updatesPanel.removeFromParent();
            updatesPanel = null;
        }
        ExchangeRequest request = findRequest(entry, updatesRequestId);
        if (request == null) {
            updatesRequestId = null;
        }
        if (chatBody == null) {
            return;
        }
        chatBody.setStyleName("chat-open-body-updates", request != null);
        if (request != null) {
            updatesPanel = new RequestUpdatesPanel(request, isConcluded(entry, request), this::closeUpdates);
            chatBody.add(updatesPanel);
        }
    }

    private void acceptRequest(ExchangeRequest request) {
        performOperation(request, true, callback -> exchangeService.accept(request.getId(), callback));
    }

    private void rejectRequest(ExchangeRequest request) {
        confirmOperation(request, "Sei sicuro di voler rifiutare questa richiesta?", () -> performOperation(request, false, callback -> exchangeService.reject(request.getId(), callback)));
    }

    private void retreatRequest(ExchangeRequest request) {
        confirmOperation(request, "Sei sicuro di voler ritirare questa richiesta?", () -> performOperation(request, false, callback -> exchangeService.retreat(request.getId(), callback)));
    }

    private void confirmOperation(ExchangeRequest request, String message, Runnable action) {
        if (operationPending || !isCurrentRequest(request)) {
            return;
        }
        String originAdvert = selectedAdvertId;
        boolean originLearning = learningSelected;
        closeConfirmDialog();

        confirmDialog = new ConfirmDialog(message, () -> {
            if (!operationPending && isCurrentSelection(originAdvert, originLearning) && isCurrentRequest(request)) {
                action.run();
            }
        });
        confirmDialog.show();
    }

    private void closeConfirmDialog() {
        if (confirmDialog != null) {
            confirmDialog.hide();
            confirmDialog = null;
        }
    }

    private boolean isCurrentSelection(String advert, boolean learning) {
        return navigationId == App.getNavigationRequest() && learningSelected == learning && Objects.equals(selectedAdvertId, advert);
    }

    private boolean isCurrentRequest(ExchangeRequest request) {
        if (navigationId != App.getNavigationRequest() || content == null) {
            return false;
        }
        AdvertRequests selected = find(currentEntries(), selectedAdvertId);
        if (selected == null || selected.getOpenRequest() == null) {
            return false;
        }
        ExchangeRequest current = selected.getOpenRequest();

        return Objects.equals(current.getId(), request.getId()) && current.getStatus() == request.getStatus() && current.getStatus()
                .isEditable();
    }

    private void performOperation(ExchangeRequest request, boolean accepting, Consumer<AsyncCallback<ExchangeRequest>> operation) {
        if (operationPending || !isCurrentRequest(request)) {
            return;
        }
        String originAdvert = selectedAdvertId;
        boolean originLearning = learningSelected;
        operationPending = true;

        operationNotice.clear();
        renderDetail();
        operation.accept(new AppCallback<>() {

            @Override
            public void onSuccess(ExchangeRequest updated) {
                if (isOutdated()) {
                    return;
                }
                reloadAfterOperation(originAdvert, originLearning, null);
            }

            @Override
            protected void onError(Throwable caught) {
                String message = ExchangeFailures.message(caught);

                if (accepting && isAcceptanceConflict(caught)) {
                    reloadAfterOperation(originAdvert, originLearning, message);
                    return;
                }
                operationPending = false;
                renderDetail();

                if (isCurrentSelection(originAdvert, originLearning)) {
                    showOperationNotice(message);
                }
            }
        });
    }

    private boolean isAcceptanceConflict(Throwable caught) {
        if (caught instanceof ExchangeRequestException exception) {
            return exception.getErrors().contains(ExchangeRequestError.TEACHER_BUSY) || exception.getErrors()
                    .contains(ExchangeRequestError.STUDENT_BUSY);
        }
        return false;
    }

    private void showOperationNotice(String message) {
        operationNotice.clear();
        InlineNotice notice = new InlineNotice(new ErrorBox(message));
        operationNotice.add(notice);
        notice.setShown(true);
    }
}