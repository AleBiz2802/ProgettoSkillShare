package it.unibo.author;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.AcceptsOneWidget;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import it.unibo.App;
import it.unibo.Page;
import it.unibo.Route;
import it.unibo.adv.*;
import it.unibo.form.FieldSection;
import it.unibo.notice.ErrorBox;
import it.unibo.profile.ProfileView;
import it.unibo.profile.User;

import java.util.List;

/** Pagina che mostra il profilo pubblico di un autore e gli annunci da lui pubblicati. */
public class AuthorGUI implements Page {
    private final AuthorServiceAsync authorService = GWT.create(AuthorService.class);
    private final AdvServiceAsync advService = GWT.create(AdvService.class);
    private final FlowPanel profilePanel = new FlowPanel();
    private final FlowPanel advList = new FlowPanel();
    private final User user;
    private final String username;
    private int navigationId;
    private ExpandableAdvertCard openCard;

    /**
     * Costruisce la pagina del profilo pubblico dell'autore.
     * @param username nome utente dell'autore da visualizzare
     * @param user     user autenticato
     */
    public AuthorGUI(User user, String username) {
        this.username = username;
        this.user = user;
    }

    /**
     * Chiude i dettagli della scheda aperta in precedenza.
     */
    private void onCardOpened(ExpandableAdvertCard card) {
        if (openCard != null && openCard != card) {
            openCard.setOpen(false);
        }

        openCard = card;
    }

    /**
     * Carica gli annunci creati dall'autore
     */
    private void loadAdvs() {
        advList.clear();
        advList.add(new Label("Caricamento annunci..."));
        final int requestNavigationId = navigationId;
        advService.retrieveAuthorsAdverts(username, new AsyncCallback<>() {
            @Override
            public void onSuccess(List<Advert> adverts) {
                if (requestNavigationId != App.getNavigationRequest()) {
                    return;
                }
                advList.clear();
                if (adverts == null || adverts.isEmpty()) {
                    Label noAdverts = new Label(
                            "Questo utente non ha ancora pubblicato annunci."
                    );
                    noAdverts.setStyleName("form-subtitle");
                    advList.add(noAdverts);
                    return;
                }
                for (Advert advert : adverts) {
                    advList.add(new ExpandableAdvertCard(user, advert, AuthorGUI.this::onCardOpened, false));
                }
            }

            @Override
            public void onFailure(Throwable caught) {
                if (requestNavigationId != App.getNavigationRequest()) {
                    return;
                }
                if (App.redirectIfSessionExpired(caught)) {
                    return;
                }
                advList.clear();
                advList.add(new ErrorBox(
                        "Errore durante il caricamento degli annunci."
                ));
            }
        });
    }

    /** Carica il profilo con dettagli pubblici dell'autore */
    private void loadAuthor() {
        profilePanel.clear();
        profilePanel.add(new Label("Caricamento profilo..."));
        final int requestNavigationId = navigationId;
        authorService.getAuthorInfo(username, new AsyncCallback<>() {

            @Override
            public void onSuccess(AuthorProfile author) {
                if (requestNavigationId != App.getNavigationRequest()) {
                    return;
                }
                profilePanel.clear();
                profilePanel.add(new ProfileView(author));
                profilePanel.add(new FieldSection("Annunci pubblicati", advList));
                loadAdvs();
            }

            @Override
            public void onFailure(Throwable caught) {
                if (requestNavigationId != App.getNavigationRequest()) {
                    return;
                }
                if (App.redirectIfSessionExpired(caught)) {
                    return;
                }
                profilePanel.clear();
                if (caught instanceof AuthorException exception
                        && exception.getError() == AuthorError.AUTHOR_NOT_FOUND) {
                    profilePanel.add(new ErrorBox(
                            AuthorError.AUTHOR_NOT_FOUND.getMessage()
                    ));
                } else {
                    profilePanel.add(new ErrorBox(
                            "Errore durante il caricamento del profilo."
                    ));
                }
            }
        });
    }

    @Override
    public void show(AcceptsOneWidget container) {
        navigationId = App.getNavigationRequest();
        profilePanel.clear();
        advList.clear();
        openCard = null;
        advList.setStyleName("adverts-list");

        FlowPanel panel = new FlowPanel();
        panel.setStyleName("form");
        panel.addStyleName("form-page");

        Button homeButton = new Button("Torna agli annunci");
        homeButton.setStyleName("btn");
        homeButton.addStyleName("profile-view-back");

        homeButton.addClickHandler(
                event -> App.navigate(Route.ADVERTS)
        );
        panel.add(profilePanel);
        panel.add(homeButton);
        container.setWidget(panel);
        loadAuthor();
    }
}
