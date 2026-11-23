package it.unibo.adv;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;
import it.unibo.App;
import it.unibo.Page;
import it.unibo.Route;
import it.unibo.form.ErrorBox;
import it.unibo.profile.User;
import it.unibo.skill.Tag;
import it.unibo.skill.TagChips;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pagina che mostra gli annunci pubblicati dall'utente autenticato
 */
public class MyAdvsGUI implements Page {
    static {
        StyleInjector.inject(MyAdvsResources.INSTANCE.css().getText());
    }

    private final AdvServiceAsync advService = GWT.create(AdvService.class);
    private final User currentUser;
    private int navigationId;

    private final FlowPanel advList = new FlowPanel();
    private final Label messageLabel = new Label();
    /**
     * Messaggio e collegamento mostrati se il profilo non ha tag; creati una volta, visibili solo dopo il clic su Nuovo annuncio
     */
    private final ErrorBox profileTagsError = new ErrorBox(AdvError.NO_PROFILE_TAGS.getMessage());

    /**
     * Costruisce la pagina per l'utente autenticato.
     *
     * @param user utente autenticato
     */
    public MyAdvsGUI(User user) {
        this.currentUser = user;
        profileTagsError.addLink("Modifica profilo", () -> App.navigate(Route.MODIFY_PROFILE));
    }

    /**
     * Mostra la pagina e recupera gli annunci dal server.
     */
    @Override
    public void show() {

        navigationId = App.getNavigationRequest();
        advList.clear();
        RootPanel.get().clear();
        FlowPanel page = new FlowPanel();
        page.setStyleName("my-advs-page");

        FlowPanel header = new FlowPanel();
        header.setStyleName("my-advs-header");
        page.add(header);

        Label title = new Label("I miei annunci");
        title.setStyleName("my-advs-title");
        header.add(title);

        FlowPanel actions = new FlowPanel();
        actions.setStyleName("my-advs-actions");
        header.add(actions);

        Button homeButton = new Button("Torna alla home");
        homeButton.setStyleName("btn");
        homeButton.addClickHandler(event -> App.navigate(Route.HOME));
        actions.add(homeButton);

        Button newAdvButton = new Button("Nuovo annuncio");
        newAdvButton.setStyleName("btn");
        newAdvButton.addStyleName("btn-primary");
        newAdvButton.addClickHandler(event -> openNewAdv());
        actions.add(newAdvButton);

        profileTagsError.setVisible(false);
        page.add(profileTagsError);

        messageLabel.setText("Caricamento annunci...");
        page.add(messageLabel);
        advList.setStyleName("my-advs-list");
        page.add(advList);

        RootPanel.get().add(page);
        loadAdvs();
    }

    /**
     * Recupera gli annunci dell'utente autenticato.
     */
    private void loadAdvs() {

        final int requestNavigationId = navigationId;

        advService.getMyAdvs(new AsyncCallback<>() {

            @Override
            public void onSuccess(List<Advert> adverts) {

                if (requestNavigationId != App.getNavigationRequest()) {
                    return;
                }

                advList.clear();
                messageLabel.setText("");

                if (adverts == null || adverts.isEmpty()) {
                    messageLabel.setText("Non hai ancora pubblicato nessun annuncio.");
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

    /**
     * Crea la scheda grafica di un annuncio.
     *
     * @param advert annuncio da visualizzare
     * @return pannello contenente le informazioni
     */
    private Widget createAdvCard(Advert advert) {
        FlowPanel card = new FlowPanel();
        card.setStyleName("my-advs-card");
        Label title = new Label(advert.getTitle());
        title.setStyleName("my-advs-card-title");
        card.add(title);
        card.add(createTagRow("Competenze insegnate:", advert.getTaughtSkills()));
        card.add(createTagRow("Controprestazione:", advert.getRequestedSkills()));
        Button modifyBtn = new Button("Modifica");
        modifyBtn.setStyleName("btn");
        modifyBtn.addStyleName("btn-primary");
        modifyBtn.setTitle("Modifica annuncio");

        modifyBtn.addClickHandler(event -> App.navigateToModifyAdvert(advert.getId()));

        card.add(modifyBtn);
        // Bottone elimina (solo se l'annuncio è eliminabile)

        Button deleteBtn = new Button("<span class=\"trash-icon\">🗑</span> Elimina");
        deleteBtn.setStyleName("my-advs-delete-btn");
        deleteBtn.setTitle("Elimina annuncio");
        deleteBtn.addClickHandler(event -> {
            DeleteAdvPopUp popUp = new DeleteAdvPopUp();
            popUp.setAdv(advert);
            popUp.setService(advService);
            popUp.setOnDeleted(this::loadAdvs);
            popUp.center();
        });
        card.add(deleteBtn);

        return card;
    }

    /**
     * Crea una riga con l'etichetta e i tag come chip.
     *
     * @param label etichetta della riga
     * @param tags  tag da mostrare; senza tag viene mostrato «Nessuna»
     * @return pannello contenente l'etichetta e i tag
     */
    private Widget createTagRow(String label, List<Tag> tags) {
        FlowPanel row = new FlowPanel();
        Label caption = new Label(label);
        caption.setStyleName("my-advs-card-label");
        row.add(caption);
        if (tags == null || tags.isEmpty()) row.add(new Label("Nessuna"));
        else row.add(new TagChips(tags));
        return row;
    }

    /**
     * Apre il modulo Nuovo annuncio oppure mostra l'errore se il profilo non contiene competenze.
     */
    private void openNewAdv() {
        if (currentUser == null || currentUser.getTag() == null || currentUser.getTag().isEmpty()) {
            profileTagsError.setVisible(true);
            return;
        }
        App.navigate(Route.NEW_ADV);
    }
}
