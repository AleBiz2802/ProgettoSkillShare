package it.unibo.adv;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;
import it.unibo.App;
import it.unibo.Page;
import it.unibo.Route;
import it.unibo.profile.User;
import it.unibo.skill.Tag;
import it.unibo.skill.TagChips;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class AdvsExplorerGUI implements Page {
    static {
        StyleInjector.inject(AdvsExplorerResources.INSTANCE.css().getText());
    }
    private final AdvServiceAsync advService = GWT.create(AdvService.class);
    private final User currentUser;
    private int navigationId;

    private final FlowPanel advList = new FlowPanel();
    private final Label messageLabel = new Label();
    public AdvsExplorerGUI(User currentUser){
        this.currentUser=currentUser;

    }
    public void show(){
            RootPanel.get().clear();
            navigationId = App.getNavigationRequest();
            advList.clear();
            RootPanel.get().clear();
            FlowPanel page = new FlowPanel();
            page.setStyleName("advs-page");

            FlowPanel header = new FlowPanel();
            header.setStyleName("advs-header");
            page.add(header);

            Label title = new Label("Annunci disponibili");
            title.setStyleName("advs-title");
            header.add(title);

            FlowPanel actions = new FlowPanel();
            actions.setStyleName("advs-actions");
            header.add(actions);

            Button homeButton = new Button("Torna alla home");
            homeButton.setStyleName("btn");
            homeButton.addClickHandler(event -> App.navigate(Route.HOME));
            actions.add(homeButton);


            messageLabel.setText("Caricamento annunci...");
            page.add(messageLabel);
            advList.setStyleName("advs-list");
            page.add(advList);

            RootPanel.get().add(page);
            loadAdvs();
    }
    private void loadAdvs() {

        final int requestNavigationId = navigationId;

        advService.getOtherUsersAdverts(new AsyncCallback<>() {

            @Override
            public void onSuccess(List<Advert> adverts) {

                if (requestNavigationId != App.getNavigationRequest()) {
                    return;
                }

                advList.clear();
                messageLabel.setText("");

                if (adverts == null || adverts.isEmpty()) {
                    messageLabel.setText("Nessun annuncio è stato pubblicato.");
                    return;
                }
                List<Advert> orderedAdverts = new ArrayList<>(adverts);
                orderedAdverts.sort(Comparator.comparing(Advert::getPublicationDate, Comparator.nullsLast(Comparator.reverseOrder())));
                for (Advert advert : orderedAdverts) {
                    advList.add(createAdvCard(advert));
                }
            }

            @Override
            public void onFailure(Throwable caught) {

                if (requestNavigationId != App.getNavigationRequest()) {
                    return;
                }

                if (App.redirectIfSessionExpired(caught)) return;
                messageLabel.setText("Errore durante il caricamento degli annunci.");
            }
        });
    }


    private Widget createAdvCard(Advert advert) {
        FlowPanel card = new FlowPanel();
        card.setStyleName("my-advs-card");
        Label title = new Label(advert.getTitle());
        title.setStyleName("my-advs-card-title");
        card.add(title);
        card.add(createTagRow("Competenze insegnate:", advert.getTaughtSkills()));
        card.add(createTagRow("Controprestazione:", advert.getRequestedSkills()));
        return card;
    }
    private Widget createTagRow(String label, List<Tag> tags) {
        FlowPanel row = new FlowPanel();
        Label caption = new Label(label);
        caption.setStyleName("my-advs-card-label");
        row.add(caption);
        if (tags == null || tags.isEmpty()) row.add(new Label("Nessuna"));
        else row.add(new TagChips(tags));
        return row;
    }
}
