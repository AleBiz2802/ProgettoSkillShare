package it.unibo.author;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.i18n.client.NumberFormat;
import com.google.gwt.user.client.ui.AcceptsOneWidget;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import it.unibo.App;
import it.unibo.AppCallback;
import it.unibo.routing.Page;
import it.unibo.routing.Route;
import it.unibo.skill.TagChips;
import it.unibo.adv.*;
import it.unibo.exchange.ExchangeHistoryEvent;
import it.unibo.form.FieldSection;
import it.unibo.notice.ErrorBox;
import it.unibo.profile.ProfileView;
import it.unibo.profile.User;

import java.util.List;

/** Pagina che mostra il profilo pubblico di un autore e gli annunci da lui pubblicati. */
public class AuthorGUI implements Page {

    /** Css injection */
    static {
        StyleInjector.inject(AuthorResources.INSTANCE.css().getText());
    }

    private final AuthorServiceAsync authorService = GWT.create(AuthorService.class);
    private final AdvServiceAsync advService = GWT.create(AdvService.class);
    private final FlowPanel profilePanel = new FlowPanel();
    private final FlowPanel advList = new FlowPanel();
    private final FlowPanel historyList = new FlowPanel();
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
        advService.retrieveAuthorsAdverts(username, new AppCallback<>() {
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
            protected void onError(Throwable caught) {
                advList.clear();
                advList.add(new ErrorBox(
                        "Errore durante il caricamento degli annunci."
                ));
            }
        });
    }

    /** Fa vedere il punteggio dell'autore
     * @param author Profilo dell'autore
     */
    private void renderScore(AuthorProfile author) {
        Label scoreLabel = new Label();
        Double score = author.getScore();
        if (score == null){
            scoreLabel.setText("L'utente non ha nessun punteggio");
        }
        else{
            scoreLabel.setText("Punteggio dell'utente: " +  NumberFormat.getPercentFormat().format(score));
        }
        scoreLabel.setStyleName("author-score");
        profilePanel.add(scoreLabel);
    }

    /** Carica lo storico degli scambi conclusi dall'autore. */
    private void loadExchangeHistory() {

        historyList.clear();
        historyList.add(new Label("Caricamento storico degli scambi..."));

        authorService.getExchangeHistory(username, new AppCallback<List<ExchangeHistoryEvent>>() {
            @Override
            public void onSuccess(List<ExchangeHistoryEvent> history) {
                if (isOutdated()) {
                    return;
                }
                renderExchangeHistory(history);
            }

            @Override
            protected void onError(Throwable caught) {
                historyList.clear();
                historyList.add(new ErrorBox("Errore durante il caricamento dello storico degli scambi."));
            }
        });
    }

    /** Visualizza lo storico degli scambi dell'autore. */
    private void renderExchangeHistory(List<ExchangeHistoryEvent> history) {

        historyList.clear();

        if (history == null || history.isEmpty()) {
            historyList.add(new Label(
                "L'utente non ha effettuato alcuno scambio"
            ));
            return;
        }

        for (ExchangeHistoryEvent event : history) {

            FlowPanel eventPanel = new FlowPanel();
            eventPanel.setStyleName("exchange-history-event");

            Label eventTitle = new Label(event.getAdvTitle());
            eventTitle.setStyleName("exchange-history-title");

            eventPanel.add(eventTitle);
            eventPanel.add(new Label("Controprestazione:"));
            eventPanel.add(new TagChips(event.getSkills()));

            historyList.add(eventPanel);
        }
    }

    /** Carica il profilo con dettagli pubblici dell'autore */
    private void loadAuthor() {
        profilePanel.clear();
        profilePanel.add(new Label("Caricamento profilo..."));
        final int requestNavigationId = navigationId;
        authorService.getAuthorInfo(username, new AppCallback<>() {

            @Override
            public void onSuccess(AuthorProfile author) {
                if (requestNavigationId != App.getNavigationRequest()) {
                    return;
                }
                profilePanel.clear();
                profilePanel.add(new ProfileView(author));
                renderScore(author);

                profilePanel.add(new FieldSection("Storico degli scambi", historyList));
                loadExchangeHistory();

                profilePanel.add(new FieldSection("Annunci pubblicati", advList));
                loadAdvs();
            }

            @Override
            protected void onError(Throwable caught) {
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

        homeButton.addClickHandler(event -> App.navigate(Route.ADVERTS));
        panel.add(profilePanel);
        panel.add(homeButton);
        container.setWidget(panel);
        loadAuthor();
    }
}
