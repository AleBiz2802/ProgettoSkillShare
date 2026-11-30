package it.unibo.adv;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.RootPanel;
import it.unibo.App;
import it.unibo.Page;
import it.unibo.Route;
import it.unibo.notice.ErrorBox;
import it.unibo.notice.WarningBox;
import it.unibo.profile.User;
import it.unibo.skill.Tag;
import it.unibo.skill.TagService;
import it.unibo.skill.TagServiceAsync;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

/**
 * Pagina degli annunci: elenca gli annunci pubblicati dagli altri utenti, dal più recente.
 * <p>
 * Ogni annuncio è una {@link ExpandableAdvertCard}: mostra titolo, autore, competenze insegnate e controprestazione, e
 * a richiesta i dettagli con l'azione «Richiedi scambio». Si apre una scheda alla volta.
 * </p>
 */
public class AdvertsGUI implements Page {
    static {
        StyleInjector.inject(AdvertsResources.INSTANCE.css().getText());
    }

    private final AdvServiceAsync advService = GWT.create(AdvService.class);
    private final TagServiceAsync tagService = GWT.create(TagService.class);
    private final User user;
    private final FlowPanel advertsList = new FlowPanel();
    private final List<Advert> allAdverts = new ArrayList<>();
    private Button searchButton;
    private boolean advertsLoaded = false;
    private AdvertSearchCriteria activeCriteria;
    private final Label messageLabel = new Label();
    /** Avviso mostrato se non ci sono annunci */
    private final WarningBox emptyWarning = new WarningBox("Non ci sono annunci disponibili.");
    private final WarningBox noResultsWarning = new WarningBox("Nessun annuncio corrisponde ai filtri selezionati.");
    /** Errore del caricamento, con il collegamento per riprovare; visibile solo dopo un guasto */
    private final ErrorBox loadError = new ErrorBox("Impossibile caricare gli annunci.");
    /** Scheda con i dettagli aperti, {@code null} se non ce n'è */
    private ExpandableAdvertCard openCard;
    private int navigationId;
    private boolean catalogLoading = false;

    private enum SortField {
        TITLE,
        PUBLICATION_DATE
    }

    private SortField sortingField = SortField.PUBLICATION_DATE;
    private boolean ascending = false;

    private final Button titleSortButton = new Button();
    private final Button dateSortButton = new Button();

    /**
     * Costruisce la pagina per l'utente autenticato.
     * @param user utente autenticato, di cui si verificano le competenze per richiedere uno scambio
     */
    public AdvertsGUI(User user) {
        this.user = user;
        loadError.addAction("Riprova", this::retry);

        titleSortButton.addClickHandler(event -> onSortSelected(SortField.TITLE));
        dateSortButton.addClickHandler(event -> onSortSelected(SortField.PUBLICATION_DATE));
    }

    /** Mostra la pagina e recupera gli annunci dal server. */
    @Override
    public void show() {
        navigationId = App.getNavigationRequest();
        allAdverts.clear();
        advertsList.clear();
        advertsLoaded = false;
        activeCriteria = null;
        openCard = null;
        RootPanel.get().clear();

        FlowPanel page = new FlowPanel();
        page.setStyleName("adverts-page");

        // Intestazione della pagina
        FlowPanel header = new FlowPanel();
        header.setStyleName("adverts-header");

        Label title = new Label("Annunci");
        title.setStyleName("adverts-title");
        header.add(title);

        Button homeButton = new Button("Torna alla home");
        homeButton.setStyleName("btn");
        homeButton.addClickHandler(event -> App.navigate(Route.HOME));
        header.add(homeButton);

        page.add(header);

        // Contenitore con due colonne
        FlowPanel layout = new FlowPanel();
        layout.setStyleName("adverts-layout");

        // Colonna sinistra: ricerca e filtri
        FlowPanel sidebar = new FlowPanel();
        sidebar.setStyleName("adverts-sidebar");

        AdvertSearchPanel searchPanel = new AdvertSearchPanel(user.getTag());

        // Comandi per applicare e rimuovere i filtri
        FlowPanel searchActions = new FlowPanel();
        searchActions.setStyleName("advert-search-actions");

        searchButton = new Button("Cerca");
        searchButton.setStyleName("btn");
        searchButton.setEnabled(false);

        Button clearFiltersButton = new Button("↺");
        clearFiltersButton.setStyleName("btn advert-search-reset");
        clearFiltersButton.setTitle("Azzera tutti i filtri");
        clearFiltersButton.getElement().setAttribute("aria-label", "Azzera tutti i filtri");

        searchActions.add(searchButton);
        searchActions.add(clearFiltersButton);

        searchPanel.setSearchActions(searchActions);
        sidebar.add(searchPanel);

        searchButton.addClickHandler(event -> {
            AdvertSearchCriteria criteria;

            try {
                criteria = searchPanel.getCriteria();
            } catch (IllegalStateException ex) {
                return;
            }

            activeCriteria = criteria;
            List<Advert> filteredAdverts = AdvertFilter.filter(allAdverts, activeCriteria);
            renderAdverts(sortAdverts(filteredAdverts, sortingField, ascending));
        });

        clearFiltersButton.addClickHandler(event -> {
            searchPanel.clear();
            activeCriteria = null;

            if (advertsLoaded) {
                renderAdverts(sortAdverts(allAdverts, sortingField, ascending));
            }
        });

        // Pulsante per riprovare il caricamento delle competenze
        Button retryCatalogButton = new Button("Riprova");
        retryCatalogButton.setStyleName("btn");
        retryCatalogButton.setVisible(false);
        sidebar.add(retryCatalogButton);

        // Caricamento del catalogo
        final int requestNavigationId = navigationId;
        catalogLoading = false;

        retryCatalogButton.addClickHandler(event -> loadCatalog(searchPanel, requestNavigationId, retryCatalogButton));

        loadCatalog(searchPanel, requestNavigationId, retryCatalogButton);

        layout.add(sidebar);

        // Colonna destra: elenco annunci
        FlowPanel content = new FlowPanel();
        content.setStyleName("adverts-content");
        FlowPanel sortPanel = new FlowPanel();

        sortPanel.setStyleName("adverts-sort-panel");

        Label sortLabel = new Label("Ordina per:");
        sortPanel.add(sortLabel);

        titleSortButton.setStyleName("adverts-sort-button");
        dateSortButton.setStyleName("adverts-sort-button");

        sortPanel.add(titleSortButton);
        sortPanel.add(dateSortButton);

        updateSortIndicators();

        content.add(sortPanel);

        messageLabel.setStyleName("adverts-message");
        messageLabel.setText("Caricamento annunci...");
        content.add(messageLabel);

        emptyWarning.setVisible(false);
        content.add(emptyWarning);

        noResultsWarning.setVisible(false);
        content.add(noResultsWarning);

        loadError.setVisible(false);
        content.add(loadError);

        advertsList.setStyleName("adverts-list");
        content.add(advertsList);

        layout.add(content);
        page.add(layout);

        RootPanel.get().add(page);

        // Il caricamento degli annunci rimane invariato
        loadAdverts();
    }

    /** Cambia l'ordinamento mantenendo i filtri applicati. */
    private void onSortSelected(SortField field) {
        changeSortField(field);
        updateSortIndicators();

        if (!advertsLoaded) {
            return;
        }

        List<Advert> visibleAdverts = new ArrayList<>(allAdverts);
        if (activeCriteria != null) {
            visibleAdverts = AdvertFilter.filter(visibleAdverts, activeCriteria);
        }
        renderAdverts(sortAdverts(visibleAdverts, sortingField, ascending));
    }

    /** Aggiorna le frecce accanto al criterio di ordinamento selezionato. */
    private void updateSortIndicators() {
        String arrow = ascending ? " ↑" : " ↓";
        titleSortButton.setText("Titolo" + (sortingField == SortField.TITLE ? arrow : ""));
        dateSortButton.setText("Data di pubblicazione"
                + (sortingField == SortField.PUBLICATION_DATE ? arrow : ""));
    }

    /**
     * Si occupa di modificare e salvare i parametri utilizzati per ordinamento da riutilizzare dopo
     * @param field il campo per cui viene fatto l'ordinamento
     */
    private void changeSortField(SortField field) {
        if (sortingField == field) {
            ascending = !ascending;
        } else {
            sortingField = field;
            ascending = field == SortField.TITLE;
        }
    }

    /**
     * Si occupa di ordinare gli annunci secondo i parametri indicati
     * @param toOrder      Lista degli annunci da ordinare
     * @param sortingField il campo per cui si ordina la lista
     * @param ascending    definisce la direzione dell'ordinamento
     * @return lista ordinata
     */
    private List<Advert> sortAdverts(List<Advert> toOrder, SortField sortingField, boolean ascending) {

        List<Advert> ordered = new ArrayList<>(toOrder);
        Comparator<Advert> comparator;
        if (sortingField == SortField.TITLE) {
            comparator = Comparator.comparing(Advert::getTitle, Comparator.nullsLast(ascending ? String.CASE_INSENSITIVE_ORDER : String.CASE_INSENSITIVE_ORDER.reversed()));
        } else {
            comparator = Comparator.comparing(Advert::getPublicationDate, Comparator.nullsLast(ascending ? Comparator.<Date>naturalOrder() : Comparator.<Date>reverseOrder()));
        }
        ordered.sort(comparator);
        return ordered;
    }

    /**
     * Carica il catalogo delle competenze. Il retry non ricarica gli annunci.
     */
    private void loadCatalog(AdvertSearchPanel searchPanel, int requestNavigationId, Button retryButton) {
        if (catalogLoading || requestNavigationId != App.getNavigationRequest()) {
            return;
        }

        catalogLoading = true;

        retryButton.setVisible(false);
        searchPanel.showCatalogLoading();

        tagService.listTags(new AsyncCallback<List<Tag>>() {

            @Override
            public void onSuccess(List<Tag> tags) {
                if (requestNavigationId != App.getNavigationRequest()) {
                    return;
                }

                catalogLoading = false;
                searchPanel.setCatalog(tags);
                retryButton.setVisible(false);
            }

            @Override
            public void onFailure(Throwable caught) {
                if (requestNavigationId != App.getNavigationRequest()) {
                    return;
                }

                catalogLoading = false;

                if (App.redirectIfSessionExpired(caught)) {
                    return;
                }

                searchPanel.showCatalogError();
                retryButton.setVisible(true);
            }
        });
    }

    /**
     * Visualizza gli annunci indicati, mantenendo il loro ordine.
     */
    private void renderAdverts(List<Advert> adverts) {
        // Chiude la scheda eventualmente aperta
        if (openCard != null) {
            openCard.setOpen(false);
            openCard = null;
        }

        // Rimuove le schede precedenti
        advertsList.clear();

        // Distingue l'assenza di annunci dall'assenza di risultati
        boolean noAdverts = allAdverts.isEmpty();
        boolean noResults = !noAdverts && adverts.isEmpty();

        emptyWarning.setVisible(noAdverts);
        noResultsWarning.setVisible(noResults);

        // Crea le nuove schede
        for (Advert advert : adverts) {
            advertsList.add(new ExpandableAdvertCard(user, advert, this::onCardOpened));
        }
    }

    /** Recupera gli annunci degli altri utenti. */
    private void loadAdverts() {
        final int requestNavigationId = navigationId;
        advService.getOtherUsersAdverts(new AsyncCallback<>() {
            @Override
            public void onSuccess(List<Advert> adverts) {
                if (requestNavigationId != App.getNavigationRequest()) {
                    return;
                }
                advertsLoaded = true;
                searchButton.setEnabled(true);
                loadError.setVisible(false);
                messageLabel.setText("");

                allAdverts.clear();
                if (adverts != null) {
                    allAdverts.addAll(adverts);
                }

                List<Advert> visibleAdverts = new ArrayList<>(allAdverts);
                if (activeCriteria != null) {
                    visibleAdverts = AdvertFilter.filter(visibleAdverts, activeCriteria);
                }
                renderAdverts(sortAdverts(visibleAdverts, sortingField, ascending));
            }

            @Override
            public void onFailure(Throwable caught) {
                if (requestNavigationId != App.getNavigationRequest() || App.redirectIfSessionExpired(caught)) {
                    return;
                }
                advertsLoaded = false;
                searchButton.setEnabled(false);
                messageLabel.setText("");
                loadError.setVisible(true);
            }
        });
    }

    /** Ripete il caricamento dopo un guasto. */
    private void retry() {
        advertsLoaded = false;
        searchButton.setEnabled(false);
        loadError.setVisible(false);
        messageLabel.setText("Caricamento annunci...");
        loadAdverts();
    }

    /** Chiude i dettagli della scheda aperta in precedenza: se ne vedono uno alla volta. */
    private void onCardOpened(ExpandableAdvertCard card) {
        if (openCard != null && openCard != card) {
            openCard.setOpen(false);
        }
        openCard = card;
    }
}
