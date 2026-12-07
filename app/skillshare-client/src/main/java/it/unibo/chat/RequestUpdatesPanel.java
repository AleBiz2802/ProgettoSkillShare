package it.unibo.chat;

import com.google.gwt.i18n.client.DateTimeFormat;
import com.google.gwt.user.client.ui.*;
import it.unibo.exchange.*;

import java.util.Date;

/** Riquadro <i>Aggiornamenti</i> della richiesta selezionata, in ordine cronologico. */
class RequestUpdatesPanel extends Composite {
    private static final DateTimeFormat AT = DateTimeFormat.getFormat("dd/MM/yyyy HH:mm");
    private static final String TITLE_TEXT = "Aggiornamenti";
    private static final String CLOSE_TEXT = "Chiudi gli aggiornamenti";
    private static final String SYSTEM_TEXT = "Sistema";
    private static final String CONCLUDED_TEXT = "Scambio concluso";
    private static final String NO_DATE_TEXT = "Data non disponibile";
    private static final String SEPARATOR_TEXT = " • ";

    /**
     * Crea il riquadro.
     * @param request   la richiesta di cui mostrare gli aggiornamenti
     * @param concluded {@code true} se lo scambio della richiesta è concluso: si aggiunge la voce <i>Scambio
     *                  concluso</i>
     * @param onClose   l'azione eseguita dal pulsante di chiusura
     */
    RequestUpdatesPanel(ExchangeRequest request, boolean concluded, Runnable onClose) {
        FlowPanel panel = new FlowPanel();
        panel.setStyleName("chat-updates");
        panel.addStyleName(RequestCard.statusStyle(request.getStatus()));

        panel.add(createTop(onClose));
        Lesson lesson = request.getLesson();
        if (lesson != null) {
            panel.add(createHeader(lesson));
        }
        panel.add(createList(request, concluded));
        initWidget(panel);
    }

    /** Crea il titolo con il pulsante di chiusura. */
    private static FlowPanel createTop(Runnable onClose) {
        Label title = new Label(TITLE_TEXT);
        title.setStyleName("chat-panel-title");

        Button close = new Button("×");
        close.setStyleName("chat-updates-close");
        close.setTitle(CLOSE_TEXT);
        close.addClickHandler(event -> onClose.run());

        FlowPanel top = new FlowPanel();
        top.setStyleName("chat-updates-top");
        top.add(title);
        top.add(close);
        return top;
    }

    /** Crea l'intestazione: data e orario della lezione della richiesta. */
    private static Label createHeader(Lesson lesson) {
        Label header = new Label(LessonDates.toText(lesson));
        header.setStyleName("chat-updates-lesson");
        return header;
    }

    /** Crea la linea del tempo degli aggiornamenti. */
    private static FlowPanel createList(ExchangeRequest request, boolean concluded) {
        FlowPanel list = new FlowPanel();
        list.setStyleName("chat-updates-list");

        ExchangeRequestUpdate previous = null;
        for (ExchangeRequestUpdate update : request.getUpdates()) {
            UpdateAuthor author = update.getAuthor();
            String authorText = switch (author) {
                case STUDENT -> request.getStudentUsername();
                case TEACHER -> request.getTeacherUsername();
                case SYSTEM -> SYSTEM_TEXT;
            };
            list.add(createEntry(update.getStatus(), update.describe(previous), update.getAt(), authorText, author == UpdateAuthor.SYSTEM));
            previous = update;
        }
        Lesson lesson = request.getLesson();
        if (concluded && lesson != null) {
            list.add(createEntry(null, CONCLUDED_TEXT, LessonDates.endOf(lesson), SYSTEM_TEXT, true));
        }
        return list;
    }

    /**
     * Crea una riga della linea del tempo.
     * @param status lo stato risultante, nel tag; {@code null} se l'aggiornamento non cambia lo stato: al posto del tag
     *               c'è un pallino
     * @param reason il motivo dell'aggiornamento
     * @param at     l'istante dell'aggiornamento, {@code null} se non è noto
     * @param author il responsabile dell'aggiornamento
     * @param system {@code true} se il responsabile è il sistema
     */
    private static FlowPanel createEntry(ExchangeRequestStatus status, String reason, Date at, String author, boolean system) {
        FlowPanel line = new FlowPanel();
        line.setStyleName("chat-update-line");

        FlowPanel tag = new FlowPanel();
        tag.setStyleName("chat-update-tag");
        if (status == null) {
            FlowPanel dot = new FlowPanel();
            dot.setStyleName("chat-update-dot");
            tag.add(dot);
        } else {
            tag.add(RequestCard.createBadge(status));
        }
        tag.add(line);

        Label reasonLabel = new Label(reason);
        reasonLabel.setStyleName("chat-update-reason");

        InlineLabel authorLabel = new InlineLabel(author == null ? "" : author);
        authorLabel.setStyleName(system ? "chat-update-system" : "chat-update-author");

        FlowPanel meta = new FlowPanel();
        meta.setStyleName("chat-update-meta");
        meta.add(new InlineLabel(at == null ? NO_DATE_TEXT : AT.format(at)));
        meta.add(new InlineLabel(SEPARATOR_TEXT));
        meta.add(authorLabel);

        FlowPanel body = new FlowPanel();
        body.setStyleName("chat-update-body");
        body.add(reasonLabel);
        body.add(meta);

        FlowPanel entry = new FlowPanel();
        entry.setStyleName("chat-update");
        if (status != null) {
            entry.addStyleName(RequestCard.statusStyle(status));
        }
        entry.add(tag);
        entry.add(body);
        return entry;
    }
}
