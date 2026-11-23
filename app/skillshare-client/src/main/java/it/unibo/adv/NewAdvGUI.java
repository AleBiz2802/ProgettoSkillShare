package it.unibo.adv;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;

import it.unibo.App;
import it.unibo.HasChanges;
import it.unibo.Page;
import it.unibo.Route;
import it.unibo.profile.User;

import java.util.List;

/**
 * Modulo per la pubblicazione di un nuovo annuncio.
 */
public class NewAdvGUI implements HasChanges, Page {

    private static final String GENERIC_ERROR = "Si è verificato un errore, riprova più tardi";

    private static final String PAGE_TITLE = "Nuovo annuncio";

    static {
        StyleInjector.inject(NewAdvResources.INSTANCE.css().getText());
    }

    private final AdvServiceAsync advService = GWT.create(AdvService.class);

    private final AdvForm advForm;

    private final Button publishButton = new Button("Pubblica");

    private int navigationId;

    public NewAdvGUI(User user) {
        advForm = new AdvForm(user == null ? List.of() : user.getTag());
    }

    @Override
    public boolean hasPendingChanges() {
        return advForm.hasPendingChanges();
    }

    @Override
    public void show() {

        navigationId = App.getNavigationRequest();

        RootPanel.get().clear();

        publishButton.setStyleName("btn");
        publishButton.addStyleName("btn-primary");
        publishButton.addClickHandler(event -> publish());

        Button cancelButton = new Button("Annulla");
        cancelButton.setStyleName("btn");
        cancelButton.addStyleName("btn-danger");
        cancelButton.addClickHandler(event -> App.navigate(Route.HOME));

        FlowPanel actions = new FlowPanel();
        actions.setStyleName("form-actions");
        actions.add(cancelButton);
        actions.add(publishButton);

        FlowPanel page = new FlowPanel();
        page.setStyleName("adv-form");
        page.add(new HTML("<h1>" + PAGE_TITLE + "</h1>"));
        page.add(advForm);

        advForm.addActions(actions);

        RootPanel.get().add(page);

        advForm.checkProfileTags();

        App.setFormListener(this);
    }

    /**
     * Valida il modulo e pubblica l'annuncio.
     */
    private void publish() {

        if (!publishButton.isEnabled() || navigationId != App.getNavigationRequest()) {
            return;
        }

        if (advForm.hasPendingTagConfirmation()) {
            advForm.showGeneralError("Attendi che la controprestazione venga confermata prima di pubblicare.");
            return;
        }

        Advert advert = advForm.buildAdvert();

        List<AdvError> errors = advForm.validate(advert);

        advForm.showErrors(errors);

        if (!errors.isEmpty()) {
            return;
        }

        publishButton.setEnabled(false);

        final int requestNavigationId = navigationId;

        advService.publish(advert, new AsyncCallback<>() {

            @Override
            public void onFailure(Throwable caught) {

                if (requestNavigationId != App.getNavigationRequest()) {
                    return;
                }

                publishButton.setEnabled(true);

                if (App.redirectIfSessionExpired(caught)) {
                    return;
                }

                if (caught instanceof it.unibo.profile.AuthException) {
                    advForm.showGeneralError("Sessione scaduta. Effettua nuovamente l'accesso per pubblicare.");
                } else if (caught instanceof AdvException advException) {
                    advForm.showErrors(advException.getErrors());
                } else {
                    advForm.showGeneralError(GENERIC_ERROR);
                }
            }

            @Override
            public void onSuccess(Advert published) {

                if (requestNavigationId != App.getNavigationRequest()) {
                    return;
                }

                App.clearFormListener();
                App.navigate(Route.HOME);
            }
        });
    }
}
