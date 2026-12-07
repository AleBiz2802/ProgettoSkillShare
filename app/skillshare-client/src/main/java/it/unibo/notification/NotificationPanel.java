package it.unibo.notification;

import java.util.List;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.safehtml.shared.SafeHtmlUtils;
import com.google.gwt.user.client.ui.*;

import it.unibo.App;
import it.unibo.AppCallback;
import it.unibo.exchange.ExchangeRequest;
import it.unibo.layout.Overlay;
import it.unibo.review.ReviewService;
import it.unibo.review.ReviewServiceAsync;
import it.unibo.routing.Route;

/** Mostra le notifiche relative alle prestazioni da recensire. */
public class NotificationPanel extends Composite {

    static {
        StyleInjector.inject(NotificationResources.INSTANCE.css().getText());
    }

    private final ReviewServiceAsync reviewService = GWT.create(ReviewService.class);

    private final Button bellButton = new Button();
    private final Label counter = new Label();

    private final FlowPanel notificationList = new FlowPanel();

    private final Overlay overlay = new Overlay(notificationList);

    private boolean loading = false;

    @Override
    protected void onLoad() {
        super.onLoad();
        refreshNotifications();
    }

    @Override
    protected void onUnload() {
        overlay.hide();
        super.onUnload();
    }

    /** Crea una notifica per una prestazione da recensire. */
    private Widget createNotification(ExchangeRequest exchange) {

        Button notification = new Button(
            "Recensisci la prestazione di "
            + exchange.getTeacherUsername()
            + " (" + exchange.getLessonDate() + ")"
        );

        notification.setStyleName("notification-item");

        notification.addClickHandler(event -> {

            overlay.hide();

            App.navigate(Route.REVIEW,exchange.getId());
        });

        return notification;
    }
    /** Visualizza le prestazioni ancora da recensire. */
    private void renderNotifications(
            List<ExchangeRequest> requests) {

        notificationList.clear();

        counter.setText(String.valueOf(requests.size()));
        counter.setVisible(!requests.isEmpty());

        Label title = new Label("Notifiche");
        title.setStyleName("notification-title");

        notificationList.add(title);

        if (requests.isEmpty()) {

            Label emptyMessage = new Label("Non hai nuove notifiche.");
            emptyMessage.setStyleName("warning-box");
            emptyMessage.addStyleName("notification-empty");
            notificationList.add(emptyMessage);

            return;
        }

        for (ExchangeRequest exchange : requests) {

            notificationList.add(createNotification(exchange));
        }
    }
    /** Aggiorna le notifiche delle prestazioni da recensire. */
    public void refreshNotifications() {

        if (loading) {
            return;
        }

        loading = true;

        reviewService.getPendingReviewRequests(
            new AppCallback<List<ExchangeRequest>>() {

                @Override
                public void onSuccess(List<ExchangeRequest> requests) {

                    loading = false;

                    if (isOutdated()) {
                        return;
                    }

                    renderNotifications(requests);
                }

                @Override
                protected void onError(Throwable caught) {

                    loading = false;

                    notificationList.clear();

                    Label errorMessage = new Label("Impossibile caricare le notifiche.");
                    errorMessage.setStyleName("error-box");
                    errorMessage.addStyleName("notification-error");
                    notificationList.add(errorMessage);

                    Button retry = new Button("Riprova");

                    retry.addClickHandler(event ->refreshNotifications());

                    notificationList.add(retry);
                }
            }
        );
    }
    /** Apre o chiude il riquadro delle notifiche. */
    private void toggleNotifications() {

        if (overlay.isShowing()) {
            overlay.hide();
        }
        else {
            overlay.showBelowAtRightEdge(bellButton);
            refreshNotifications();
        }
    }

    public NotificationPanel() {

        FlowPanel panel = new FlowPanel();
        panel.setStyleName("notification-panel");

        bellButton.setStyleName("notification-bell");

        bellButton.setHTML(SafeHtmlUtils.fromSafeConstant( NotificationResources.INSTANCE.bellIcon().getText()));

        bellButton.setTitle("Notifiche");
        bellButton.getElement().setAttribute("aria-label", "Notifiche");

        counter.setStyleName("notification-counter");
        counter.setVisible(false);

        notificationList.setStyleName("notification-list");

        bellButton.addClickHandler(event -> toggleNotifications());

        panel.add(bellButton);
        panel.add(counter);

        initWidget(panel);
    }
}