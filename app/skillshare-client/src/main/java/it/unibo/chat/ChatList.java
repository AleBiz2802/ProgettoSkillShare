package it.unibo.chat;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import it.unibo.App;
import it.unibo.AppCallback;
import it.unibo.notice.ErrorBox;
import it.unibo.notice.ErrorMessages;
import it.unibo.notice.InlineNotice;
import it.unibo.notice.WarningBox;
import it.unibo.profile.UserBadge;
import it.unibo.routing.Route;

import java.util.List;

/**
 * Elenco delle chat dell'utente, ciascuna con lo {@link UserBadge} dell'altro utente.
 * <p>
 * La chat aperta è evidenziata; selezionare lo {@code UserBadge} di una chat apre {@link Route#CHAT} con il suo
 * username, mentre selezionare quello della chat già aperta porta al profilo dell'utente ({@link Route#VIEW_AUTHOR}).
 * Le chat non lette sono evidenziate, tranne quella aperta. Senza chat mostra un {@link WarningBox}; se il caricamento
 * fallisce, un {@link ErrorBox} con {@link ErrorMessages#GENERIC_ERROR} e l'azione "Riprova", che rilegge le chat.
 * </p>
 * <p>
 * Finché è agganciata al documento è osservatrice di {@link ChatUpdates}: a ogni aggiornamento rilegge le chat.
 * </p>
 * @implNote Le classi {@code chat-*} sono definite in {@code chat.css}, iniettato da {@link ChatGUI}, di cui la lista è
 * una parte. <br> Carica le chat alla creazione.
 */
class ChatList extends Composite {
    private static final int AVATAR_SIZE = 40;
    private static final String EMPTY_TEXT = "Non hai ancora inviato o ricevuto alcuna Richiesta";
    private static final String RETRY_TEXT = "Riprova";

    private final ChatServiceAsync service = GWT.create(ChatService.class);
    private final FlowPanel list = new FlowPanel();
    private final Label title = new Label("Chat");
    private final String openUsername;
    /** Eseguito quando le chat sono state caricate e mostrate; non se non ce ne sono o se il caricamento fallisce. */
    private final Runnable onChatsShown;
    /** Rilegge le chat a ogni aggiornamento */
    private final ChatUpdateObserver updateObserver = update -> loadChats();
    /** {@code true} se {@link #onChatsShown} è già stato eseguito */
    private boolean chatsShown;

    /**
     * Crea l'elenco e avvia il caricamento delle chat.
     * @param openUsername username dell'altro utente della chat aperta, da evidenziare; {@code null} se nessuna chat è
     *                     aperta
     * @param onChatsShown eseguito quando le chat sono state caricate e mostrate la prima volta; non se non ce ne sono
     *                     o se il caricamento fallisce
     */
    ChatList(String openUsername, Runnable onChatsShown) {
        this.openUsername = openUsername;
        this.onChatsShown = onChatsShown;
        title.setStyleName("chat-list-title");
        list.setStyleName("chat-list");
        list.add(title);
        initWidget(list);

        loadChats();
    }

    /** Si registra tra gli osservatori degli aggiornamenti quando è agganciata al documento. */
    @Override
    protected void onLoad() {
        super.onLoad();
        ChatUpdates.INSTANCE.attach(updateObserver);
    }

    /** Si toglie dagli osservatori quando viene staccata dal documento. */
    @Override
    protected void onUnload() {
        ChatUpdates.INSTANCE.detach(updateObserver);
        super.onUnload();
    }

    /**
     * Legge le chat dal server e le mostra al posto di quelle mostrate.
     * @implNote Se una rilettura fallisce l'elenco mostrato resta com'è; solo il primo caricamento mostra l'errore.
     */
    private void loadChats() {
        service.getChats(new AppCallback<>() {
            @Override
            public void onSuccess(List<ChatSummary> chats) {
                if (isOutdated()) {
                    return;
                }
                showChats(chats);
            }

            @Override
            protected void onError(Throwable caught) {
                if (list.getWidgetCount() == 1) {
                    showLoadError();
                }
            }
        });
    }

    /** Mostra l'errore di caricamento, con l'azione che toglie il riquadro e rilegge le chat. */
    private void showLoadError() {
        ErrorBox error = new ErrorBox(ErrorMessages.GENERIC_ERROR);
        error.addAction(RETRY_TEXT, () -> {
            error.removeFromParent();
            loadChats();
        });
        list.add(error);
    }

    /** Mostra una voce per ogni chat, o l'avviso se non ce ne sono. */
    private void showChats(List<ChatSummary> chats) {
        list.clear();
        list.add(title);
        if (chats == null || chats.isEmpty()) {
            WarningBox noRequests = new WarningBox(EMPTY_TEXT);
            noRequests.addAction("Trovane una", () -> App.navigate(Route.ADVERTS));
            list.add(new InlineNotice(noRequests));
            return;
        }
        for (ChatSummary chat : chats) {
            list.add(createItem(chat));
        }
        if (!chatsShown) {
            chatsShown = true;
            onChatsShown.run();
        }
    }

    /** Crea la voce di una chat: lo {@code UserBadge} dell'altro utente, che al clic apre la chat. */
    private UserBadge createItem(ChatSummary chat) {
        String username = chat.getUsername();
        UserBadge badge = new UserBadge(username, AVATAR_SIZE);
        badge.addStyleName("chat-list-item");

        if (username.equals(openUsername)) {
            badge.addStyleName("chat-list-item-open");
            badge.setAction("Apri il profilo di " + username, () -> App.navigate(Route.VIEW_AUTHOR, username));
        } else {
            badge.setStyleName("chat-list-item-unread", chat.isUnread());
            badge.setAction("Apri la chat con " + username + (chat.isUnread() ? " (non letta)" : ""),
                    () -> App.navigate(Route.CHAT, ChatGUI.parameter(username, null))
            );
        }
        return badge;
    }
}
