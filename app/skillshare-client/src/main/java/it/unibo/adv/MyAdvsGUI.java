package it.unibo.adv;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;
import it.unibo.App;
import it.unibo.Page;
import it.unibo.Route;
import it.unibo.notice.ErrorBox;
import it.unibo.notice.WarningBox;
import it.unibo.profile.User;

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
    /** Avviso mostrato se l'utente non ha annunci */
    private final WarningBox emptyWarning = new WarningBox("Non hai ancora pubblicato nessun annuncio.");
    /** Errore del caricamento, con il collegamento per riprovare; visibile solo dopo un guasto */
    private final ErrorBox loadError = new ErrorBox("Impossibile caricare gli annunci.");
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
        profileTagsError.addAction("Modifica profilo", () -> App.navigate(Route.MODIFY_PROFILE));
        loadError.addAction("Riprova", this::retry);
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
        emptyWarning.setVisible(false);
        page.add(emptyWarning);
        loadError.setVisible(false);
        page.add(loadError);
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

                boolean empty = adverts == null || adverts.isEmpty();
                emptyWarning.setVisible(empty);
                if (empty) {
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
                messageLabel.setText("");
                loadError.setVisible(true);
            }
        });
    }

    /** Ripete il caricamento dopo un guasto. */
    private void retry() {
        loadError.setVisible(false);
        messageLabel.setText("Caricamento annunci...");
        loadAdvs();
    }

    /**
     * Crea la scheda grafica di un annuncio.
     *
     * @param advert annuncio da visualizzare
     * @return pannello contenente le informazioni
     */
    private Widget createAdvCard(Advert advert) {
        AdvertCard card = new AdvertCard(advert, false);
        Button modifyBtn = new Button("Modifica");
        modifyBtn.setStyleName("btn");
        modifyBtn.addStyleName("btn-primary");
        modifyBtn.setTitle("Modifica annuncio");
        modifyBtn.addClickHandler(event -> App.navigate(Route.MODIFY_ADV, advert.getId()));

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
        FlowPanel actions = new FlowPanel();
        actions.setStyleName("advert-card-actions");
        actions.add(modifyBtn);
        actions.add(deleteBtn);
        card.add(actions);

        return card;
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
