package it.unibo.chat;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.AnchorElement;
import com.google.gwt.dom.client.Document;
import com.google.gwt.dom.client.Element;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.i18n.client.DateTimeFormat;
import com.google.gwt.safehtml.shared.UriUtils;
import com.google.gwt.user.client.ui.*;
import it.unibo.AppCallback;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Area dei messaggi della chat aperta: i messaggi, con data e ora, e sotto il campo per scriverne uno nuovo. */
class MessagesPanel extends Composite {
    private static final DateTimeFormat SENT_AT = DateTimeFormat.getFormat("dd/MM/yyyy HH:mm");
    private static final String[] SCHEMES = {"https://", "http://"};
    /** Segni che chiudono una frase dopo un indirizzo, ma non ne fanno parte */
    private static final String CONCLUDING_PUNCTUATION = ".,;:!?)]}>'\"»";
    private static final String PLACEHOLDER = "Scrivi un messaggio";
    private final ChatServiceAsync service = GWT.create(ChatService.class);
    private final String currentUsername;
    private final String counterpart;
    private final FlowPanel list = new FlowPanel();
    private final TextBox field = new TextBox();
    private final Button send = new Button("Invia");
    /** ID dei messaggi già mostrati */
    private final Set<String> shownIds = new HashSet<>();

    /**
     * Crea l'area dei messaggi, senza messaggi.
     * @param currentUsername username dell'utente: i suoi messaggi stanno a destra
     * @param counterpart     username dell'altro utente della chat: il destinatario dei messaggi inviati
     */
    MessagesPanel(String currentUsername, String counterpart) {
        this.currentUsername = currentUsername;
        this.counterpart = counterpart;

        list.setStyleName("chat-messages-list");
        list.getElement().setAttribute("role", "log");

        field.setStyleName("chat-messages-field");
        field.getElement().setAttribute("placeholder", PLACEHOLDER);
        field.getElement().setAttribute("aria-label", PLACEHOLDER);
        field.addKeyDownHandler(event -> {
            if (event.getNativeKeyCode() == KeyCodes.KEY_ENTER) {
                send();
            }
        });
        send.setStyleName("btn");
        send.addStyleName("btn-primary");
        send.addClickHandler(event -> send());

        FlowPanel form = new FlowPanel();
        form.setStyleName("chat-messages-form");
        form.add(field);
        form.add(send);

        FlowPanel panel = new FlowPanel();
        panel.setStyleName("chat-messages");
        panel.add(list);
        panel.add(form);
        initWidget(panel);
    }

    /** Aggiunge a un elemento il testo di un messaggio */
    private static void appendTextWithLinks(Element parent, String text) {
        Document document = Document.get();
        int position = 0;
        while (position < text.length()) {
            int start = findScheme(text, position);
            if (start < 0) { // se non restano link validi, aggiunge il resto del testo e termina
                parent.appendChild(document.createTextNode(text.substring(position)));
                break;
            }
            int end = linkEnd(text, start);
            parent.appendChild(document.createTextNode(text.substring(position, start)));
            String address = text.substring(start, end);
            if (hasHost(address)) {
                parent.appendChild(createLink(address));
            } else { // solo lo schema, senza indirizzo: resta testo
                parent.appendChild(document.createTextNode(address));
            }
            position = end;
        }
    }

    /** Crea il collegamento a un indirizzo web, che si apre in una nuova scheda. */
    private static AnchorElement createLink(String address) {
        AnchorElement link = Document.get().createAnchorElement();
        link.setHref(UriUtils.fromString(address));
        link.setTarget("_blank");
        link.setInnerText(address);
        return link;
    }

    /** @return la posizione del primo schema corretto da {@code from} in poi; -1 se non ce ne sono */
    private static int findScheme(String text, int from) {
        int result = -1;
        for (String scheme : SCHEMES) {
            int index = text.indexOf(scheme, from);
            if (index > -1 && (result < 0 || index < result)) {
                result = index;
            }
        }
        return result;
    }

    /**
     * @param text  il testo in cui cercare la fine dell'indirizzo
     * @param start la posizione del primo carattere di uno schema valido
     * @return la posizione del primo carattere dopo l'indirizzo, che non fa parte dell'indirizzo stesso
     */
    private static int linkEnd(String text, int start) {
        int end = start;
        while (end < text.length() && text.charAt(end) > ' ') {
            end++;
        }
        while (end > start && CONCLUDING_PUNCTUATION.indexOf(text.charAt(end - 1)) >= 0) {
            end--;
        }
        return end;
    }

    /** @return {@code true} se dopo lo schema c'è almeno un carattere */
    private static boolean hasHost(String address) {
        for (String scheme : SCHEMES) {
            if (address.startsWith(scheme)) {
                return address.length() > scheme.length();
            }
        }
        return false;
    }

    /**
     * Aggiunge i messaggi in fondo, nell'ordine dato.
     * @param newMessages i messaggi da aggiungere; quelli già mostrati (stesso ID) vengono ignorati
     */
    void addMessages(List<ChatMessage> newMessages) {
        boolean added = false;
        for (ChatMessage message : newMessages) {
            if (shownIds.add(message.getId())) {
                list.add(createMessageBubble(message));
                added = true;
            }
        }
        if (added) {
            list.getElement().setScrollTop(list.getElement().getScrollHeight());
        }
    }

    private FlowPanel createMessageBubble(ChatMessage message) {
        FlowPanel text = new FlowPanel();
        text.setStyleName("chat-message-text");
        appendTextWithLinks(text.getElement(), message.getText());
        Label sentAt = new Label(SENT_AT.format(message.getSentAt()));
        sentAt.setStyleName("chat-message-time");

        FlowPanel bubble = new FlowPanel();
        bubble.setStyleName("chat-message");
        bubble.addStyleName(currentUsername.equals(message.getSenderUsername()) ? "chat-message-own" : "chat-message-other");

        bubble.add(text);
        bubble.add(sentAt);
        return bubble;
    }

    /** Invia il testo del campo; */
    private void send() {
        String text = field.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        setSending(true);

        service.sendMessage(counterpart, text, new AppCallback<>() {
            @Override
            public void onSuccess(ChatMessage sent) {
                if (isOutdated()) {
                    return;
                }
                field.setText("");
                setSending(false);
                addMessages(List.of(sent));
            }

            @Override
            protected void onError(Throwable caught) {
                setSending(false);
                ChatGUI.showFailure(caught);
            }
        });
    }

    /** Disabilita campo e pulsante durante l'invio; a invio finito li riabilita e rimette il cursore nel campo. */
    private void setSending(boolean sending) {
        field.setEnabled(!sending);
        send.setEnabled(!sending);
        if (!sending) {
            field.setFocus(true);
        }
    }
}
