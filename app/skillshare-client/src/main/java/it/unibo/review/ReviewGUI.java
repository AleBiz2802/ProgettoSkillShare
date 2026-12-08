package it.unibo.review;

import java.util.List;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.ui.*;

import it.unibo.AppCallback;
import it.unibo.adv.*;
import it.unibo.exchange.ExchangeRequest;
import it.unibo.profile.User;
import it.unibo.routing.Page;
import it.unibo.routing.Route;
import it.unibo.routing.Router;

public class ReviewGUI implements Page {

    static {
        StyleInjector.inject(
            ReviewResources.INSTANCE.css().getText()
        );
    }

    private final String exchangeRequestId;

    private final AdvServiceAsync advService = GWT.create(AdvService.class);
    private final ReviewServiceAsync reviewService = GWT.create(ReviewService.class);

    public ReviewGUI(User user, String exchangeRequestId) {
        this.exchangeRequestId = exchangeRequestId;
    }

    /** Carica l'annuncio associato allo scambio da recensire. */
    private void loadAdvert(FlowPanel page,ExchangeRequest exchange) {

        Label loading = new Label("Caricamento annuncio...");
        page.add(loading);

        advService.getOtherUsersAdvert(exchange.getAdvertId(),new AppCallback<Advert>() {

                @Override
                public void onSuccess(Advert advert) {

                    if (isOutdated()) {
                        return;
                    }

                    page.remove(loading);

                    if (advert == null) {
                        page.add(new Label(
                            "Annuncio non disponibile."
                        ));
                        return;
                    }

                    Label subtitle = new Label(
                        "Stai recensendo il seguente annuncio:"
                    );

                    subtitle.setStyleName("review-subtitle");

                    page.add(subtitle);

                    page.add(new AdvertCard(advert, true));

                    page.add(new ReviewForm(
                        advert.getId(),
                        exchange.getId()
                    ));
                }

                @Override
                protected void onError(Throwable caught) {
                     if (isOutdated()) {
                        return;
                    }
                    page.remove(loading);
                    page.add(new Label("Impossibile caricare l'annuncio."));
                }
            }
        );
    }
    /** Carica lo scambio da recensire verificandone l'idoneità. */
    private void loadExchange(FlowPanel page) {

        Label loading = new Label("Caricamento prestazione...");
        page.add(loading);

        reviewService.getPendingReviewRequests(
            new AppCallback<List<ExchangeRequest>>() {

                @Override
                public void onSuccess(List<ExchangeRequest> requests) {

                    if (isOutdated()) {
                        return;
                    }

                    page.remove(loading);

                    for (ExchangeRequest exchange : requests) {

                        if (exchangeRequestId.equals(exchange.getId())) {
                            loadAdvert(page, exchange);
                            return;
                        }
                    }

                    page.add(new Label("Questa prestazione non è recensibile."));
                }

                @Override
                protected void onError(Throwable caught) {
                     if (isOutdated()) {
                        return;
                    }
                    page.remove(loading);
                    page.add(new Label("Impossibile caricare la prestazione."));
                }
            }
        );
    }

    @Override
    public void show(AcceptsOneWidget container) {
        FlowPanel page = new FlowPanel();
        page.setStyleName("review-page");

        HTML title = new HTML("<h1>Scrivi una recensione</h1>");
        page.add(title);

        Button backButton = new Button("Torna agli annunci");
        backButton.setStyleName("btn");
        backButton.addStyleName("review-back-button");

        backButton.addClickHandler(event ->Router.navigateBack(Route.ADVERTS, null));

        page.add(backButton);
        container.setWidget(page);

        if (exchangeRequestId == null || exchangeRequestId.isBlank()) {
            page.add(new Label("Prestazione non disponibile."));
            return;
        }

        loadExchange(page);
    }
}