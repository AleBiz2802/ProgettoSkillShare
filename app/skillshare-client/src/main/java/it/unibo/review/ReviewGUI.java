package it.unibo.review;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.ui.*;

import it.unibo.AppCallback;
import it.unibo.adv.*;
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

    private final String advertId;

    private final AdvServiceAsync advService =
        GWT.create(AdvService.class);

    public ReviewGUI(User user, String advertId) {
        this.advertId = advertId;
    }

    @Override
    public void show(AcceptsOneWidget container) {
        FlowPanel page = new FlowPanel();
        page.setStyleName("review-page");

        HTML title = new HTML("<h1>Scrivi una recensione</h1>");
        page.add(title);

        Button backButton = new Button("Torna agli annunci");
        backButton.setStyleName("btn");
        backButton.addClickHandler(event ->
            Router.navigateBack(Route.ADVERTS, null)
        );

        page.add(backButton);
        container.setWidget(page);

        if (advertId == null) {
            page.add(new Label("Annuncio non disponibile."));
            return;
        }

        Label loading = new Label("Caricamento annuncio...");
        page.add(loading);

        advService.getOtherUsersAdvert(
            advertId, new AppCallback<Advert>() {

            @Override
            public void onSuccess(Advert advert) {
                if (isOutdated()) {
                    return;
                }

                page.remove(loading);

                if (advert == null) {
                    page.add(new Label("Annuncio non disponibile."));
                    return;
                }

                Label subtitle = new Label("Stai recensendo il seguente annuncio:");

                subtitle.setStyleName("review-subtitle");

                page.add(subtitle);
                page.add(new AdvertCard(advert, true));
                page.add(new ReviewForm(advert.getId()));
            }

            @Override
            protected void onError(Throwable caught) {
                page.remove(loading);

                page.add(new Label(
                    "Impossibile caricare l'annuncio."
                ));
            }
        });
    }
}