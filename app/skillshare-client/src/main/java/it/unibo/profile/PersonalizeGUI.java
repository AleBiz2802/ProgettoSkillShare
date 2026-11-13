package it.unibo.profile;

import java.util.ArrayList;
import java.util.List;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;

import it.unibo.App;
import it.unibo.Page;
import it.unibo.Route;

import it.unibo.skill.Tag;


/**
 * Gestisce la schermata di aggiungere i campi personalizzati
 * <p>
 * La classe si occupa della creazione del form, dell'aggiornamento dei campi al lato client
 * e dell'invio della richiesta di aggiornamento al server tramite PersonalizationService
 * </p>
 *
 * @implNote Foto viene spedito al server con {@code PhotoUploadServlet} mentre la bio e le competenze attraverso il {@link PersonalizationService}.
 * This decision is made because the service cannot transfer a file to the server
 */
public class PersonalizeGUI implements Page {
    private final PersonalizationServiceAsync personalizationService = GWT.create(PersonalizationService.class);
    private List<Tag> tempTag = new ArrayList<Tag>();

    private void inviaDatiProfilo(TextBox bioField, Button salvaDati, Label resultMessage) {
        personalizationService.updateProfile(bioField.getText().trim(), new ArrayList<>(tempTag), new AsyncCallback<Utente>() {
            @Override
            public void onSuccess(Utente updatedUser) {
                resultMessage.setText("Modifiche effettuate con successo!");
                App.navigate(Route.HOME);
            }
            @Override
            public void onFailure(Throwable caught) {
                salvaDati.setEnabled(true);
                if (App.redirectIfSessionExpired(caught))
                    return;
                if (caught instanceof ProfileException profileException) {
                    if (profileException.getError() == ProfileError.BIO_TOO_LONG) {
                        resultMessage.setText("La biografia supera i 500 caratteri");
                        return;
                    }
                    if (profileException.getError() == ProfileError.DUPLICATE_TAGS) {
                        resultMessage.setText("Sono presenti competenze duplicate");
                        return;
                    }
                }
                if (caught instanceof it.unibo.skill.TagException) {
                    resultMessage.setText("Una delle competenze inserite non è valida");
                    return;
                }
                resultMessage.setText("Si e' verificato un errore, riprova piu' tardi");
            }
        });
    }

    /**
     * Verifica che non ci sono due competenze con lo stesso nome
     */
    public boolean TagEsistente(String nome, List<Tag> competenze) {
        for (Tag c : competenze) {
            if (c.getName() != null && c.getName().trim().equalsIgnoreCase(nome.trim())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void show() {
        RootPanel.get().clear();

        HTML title = new HTML("<h1>Benvenuto</h1>");
        HTML subtitle = new HTML("<h3>Per completare il profilo, per favore riempire i campi.</h3>");
        HTML infoText = new HTML("<h3>Se non vuoi farlo ora, puoi sempre accedere alla pagina della modificazione cliccando sul tuo immagine.</h3>");

        Label resultMessage = new Label();

        // Campi del form
        Label bioDescription = new Label("Inserisci una biografia");
        TextBox bioField = new TextBox();

        AuthServiceAsync authService = GWT.create(AuthService.class);
        authService.currentUser(new AsyncCallback<Utente>() {

            @Override
            public void onSuccess(Utente user) {
                if (user != null && user.getBio() != null) {
                    bioField.setText(user.getBio());
                }
            }

            @Override
            public void onFailure(Throwable caught) {
                resultMessage.setText("La bozza del bio non e' salvata");
            }
        });

        Label fotoDescription = new Label("Clicchi per scegliere una foto");
        FileUpload fotoUpload = new FileUpload();
        fotoUpload.setName("foto");
        fotoUpload.getElement().setAttribute("accept", "image/png,image/jpeg,image/gif,image/webp");


        // Il FileUpload va dentro un FormPanel per essere inviato come multipart/form-data
        FormPanel fotoForm = new FormPanel();
        fotoForm.setEncoding(FormPanel.ENCODING_MULTIPART);
        fotoForm.setMethod(FormPanel.METHOD_POST);
        fotoForm.setAction(GWT.getModuleBaseURL() + "upload-photo");
        fotoForm.setWidget(fotoUpload);

        Label competenzeDescription = new Label("Aggiungere una Tag alla volta");
        TextBox tagName = new TextBox();
        Button addTag = new Button("Aggiungi Tag");
        Label tagError = new Label();

        Button salvaDati = new Button("Salva e torna in home");


        // Dopo l'upload (se la foto c'è) il form notifica l'esito: solo allora si invia il resto
        fotoForm.addSubmitCompleteHandler(event -> {
            String results = event.getResults();
            if (results != null && results.contains("UPLOAD_SUCCESS")) {
                inviaDatiProfilo(bioField, salvaDati, resultMessage);
            } else {
                salvaDati.setEnabled(true);
                resultMessage.setText("Errore durante il caricamento della foto: " + (results == null ? "Risposta vuota" : results));
            }
        });

        //Logica di salvaDati
        salvaDati.addClickHandler(event -> {
            salvaDati.setEnabled(false);
            resultMessage.setText("Modifiche in corso..");

            String filename = fotoUpload.getFilename();
            if (filename != null && !filename.trim().isEmpty()) {
                fotoForm.submit();
            } else {
                inviaDatiProfilo(bioField, salvaDati, resultMessage); // nessuna foto scelta
            }
        });

        //Logica del addTag
        addTag.addClickHandler(event -> {
            String name = tagName.getText().trim();

            if (TagEsistente(name, tempTag)) {
                tagError.setText("Hai già aggiunto una Tag con questo nome");
            } else {
                Tag Tag = new Tag(name);
                tempTag.add(Tag);
                tagName.setText("");
                tagError.setText("");
            }
        });

        //Pannello principale della pagina
        VerticalPanel mainPanel = new VerticalPanel();
        mainPanel.setSpacing(10);

        mainPanel.add(title);
        mainPanel.add(subtitle);
        mainPanel.add(infoText);

        mainPanel.add(bioDescription);
        mainPanel.add(bioField);

        mainPanel.add(fotoDescription);
        mainPanel.add(fotoForm);

        mainPanel.add(competenzeDescription);
        mainPanel.add(tagName);
        mainPanel.add(addTag);
        mainPanel.add(tagError);

        mainPanel.add(salvaDati);
        mainPanel.add(resultMessage);

        RootPanel.get().add(mainPanel);
    }
}


