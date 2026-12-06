package it.unibo.exchange;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.ui.AcceptsOneWidget;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.i18n.client.DateTimeFormat;
import com.google.gwt.user.client.ui.Widget;
import com.google.gwt.dom.client.StyleInjector;

import it.unibo.App;
import it.unibo.adv.TimeSlot;
import it.unibo.adv.calendar.TimeSlotCalendar;
import it.unibo.chat.ChatGUI;
import it.unibo.control.ActionLink;
import it.unibo.routing.Route;
import it.unibo.skill.Tag;
import it.unibo.skill.TagChips;
import it.unibo.AppCallback;
import it.unibo.notice.ErrorBox;
import it.unibo.notice.WarningBox;
import it.unibo.routing.Page;

import java.util.List;
import java.util.Date;

/**
 * Pagina che mostra le richieste di scambio ricevute.
 */
public class ReceivedRequestsGUI implements Page {

    static {
        StyleInjector.inject(ReceivedRequestsResources.INSTANCE.css().getText());
    }

    private final ExchangeRequestServiceAsync exchangeService = GWT.create(ExchangeRequestService.class);

    private final FlowPanel requestList = new FlowPanel();

    @Override
    public void show(AcceptsOneWidget container) {
        FlowPanel page = new FlowPanel();
        page.setStyleName("received-requests-page");

        Label title = new Label("Gestione richieste");
        title.setStyleName("received-requests-title");

        requestList.setStyleName("received-requests-list");

        page.add(title);
        page.add(requestList);

        container.setWidget(page);

        loadRequests();
    }

    private void loadRequests() {
        requestList.clear();
        requestList.add(new Label("Caricamento richieste..."));

        exchangeService.getReceivedRequests(new AppCallback<List<ReceivedExchangeRequest>>() {

            @Override
            public void onSuccess(List<ReceivedExchangeRequest> requests) {
                if (isOutdated()) {
                    return;
                }

                renderRequests(requests);
            }

            @Override
            protected void onError(Throwable caught) {
                requestList.clear();

                ErrorBox error = new ErrorBox("Impossibile caricare le richieste ricevute.");

                error.addAction("Riprova", ReceivedRequestsGUI.this::loadRequests);

                requestList.add(error);
            }
        });
    }

    private void renderRequests(List<ReceivedExchangeRequest> requests) {
        requestList.clear();

        if (requests == null || requests.isEmpty()) {
            requestList.add(new WarningBox("Non hai ancora ricevuto richieste."));
            return;
        }

        for (ReceivedExchangeRequest received : requests) {
            requestList.add(createRequestCard(received));
        }
    }

    private Widget createRequestCard(ReceivedExchangeRequest received) {
        ExchangeRequest request = received.getRequest();

        FlowPanel card = new FlowPanel();
        card.setStyleName("received-request-card");

        Label title = new Label(hasText(received.getAdvertTitle()) ? received.getAdvertTitle() : "Titolo non disponibile");

        title.setStyleName("received-request-card-title");
        card.add(title);

        Label status = new Label(request.getStatus() != null ? request.getStatus()
                                                               .getLabel() : "Stato non disponibile");

        status.setStyleName("received-request-status");
        card.add(createRow("Stato", status));

        String student = request.getStudentUsername();

        Widget studentWidget = hasText(student) ? new ActionLink(student, () -> App.navigate(Route.VIEW_AUTHOR, student)) : new Label("Studente non disponibile");

        card.add(createRow("Studente", studentWidget));

        card.add(createRow("Fascia oraria", new Label(formatTimeSlot(request.getTimeSlot()))));

        card.add(createRow("Data proposta", new Label(formatDate(request.getLessonDate()))));

        card.add(createRow("Competenze di interesse", createTags(request.getInterestedSkills())));

        card.add(createRow("Tag offerti", createTags(request.getOfferedSkills())));

        if (hasText(student) && hasText(request.getAdvertId()) && hasText(request.getId())) {

            ActionLink chatLink = new ActionLink("Apri chat", () -> App.navigate(Route.CHAT, ChatGUI.parameter(student, request.getAdvertId(), request.getId())));

            FlowPanel actions = new FlowPanel();
            actions.setStyleName("received-request-actions");
            actions.add(chatLink);

            card.add(actions);
        }

        return card;
    }

    private static Widget createRow(String caption, Widget content) {
        FlowPanel row = new FlowPanel();
        row.setStyleName("received-request-row");

        Label label = new Label(caption);
        label.setStyleName("received-request-caption");

        row.add(label);
        row.add(content);

        return row;
    }

    private static Widget createTags(List<Tag> tags) {
        if (tags == null) {
            return new Label("Non disponibili");
        }

        return tags.isEmpty() ? new Label("Nessuna") : new TagChips(tags);
    }

    private static String formatDate(String date) {
        Date parsed = LessonDates.fromIso(date);

        return parsed == null ? "Data non disponibile" : DateTimeFormat.getFormat("EEEE d MMMM yyyy").format(parsed);
    }

    private static String formatTimeSlot(TimeSlot slot) {
        if (slot == null || slot.getDay() == null || slot.getStartTime() < 0 || slot.getEndTime() > 1440 || slot.getEndTime() <= slot.getStartTime()) {

            return "Fascia oraria non disponibile";
        }

        return slot.getDay()
                .getFullName() + ", " + TimeSlotCalendar.formatTime(slot.getStartTime()) + " – " + TimeSlotCalendar.formatTime(slot.getEndTime());
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}