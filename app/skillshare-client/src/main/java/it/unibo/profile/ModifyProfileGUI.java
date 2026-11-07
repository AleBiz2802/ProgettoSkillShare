package it.unibo.profile;

import java.util.ArrayList;
import java.util.List;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;
import it.unibo.HasChanges;

import it.unibo.App;

import it.unibo.skill.Tag;

/**
 * Gestisce la schermata di modifica del profilo.
 * <p>
 * La classe si occupa della creazione del form, dell'aggiornamento
 * dei campi lato client e dell'invio delle modifiche al server.
 * </p>
 *
 * @implNote La foto viene inviata tramite PhotoUploadServlet,
 * mentre la biografia e le competenze vengono aggiornate
 * attraverso il servizio di personalizzazione.
 */
public class ModifyProfileGUI implements HasChanges {
    private final PersonalizationServiceAsync personalizationService = GWT.create(PersonalizationService.class);
    private final AuthServiceAsync authService = GWT.create(AuthService.class);
    private List<Tag> competenzeModificate = new ArrayList<>();
    private TextBox bioField;
    private String initialBio = "";
    private List<String> initialTagNames = new ArrayList<>();


    /**
     * Verifica se la biografia o i tag sono stati modificati
     * rispetto ai valori caricati inizialmente.
     *
     * @return true se sono presenti modifiche non salvate
     */
    @Override
    public boolean hasPendingChanges() {
        if (bioField == null) {
            return false;
        }

        if (!bioField.getText().trim().equals(initialBio.trim())) {
            return true;
        }

        if (competenzeModificate.size() != initialTagNames.size()) {
            return true;
        }

        for (int i = 0; i < competenzeModificate.size(); i++) {
            String currentTagName = competenzeModificate.get(i).getName();

            if (!currentTagName.equals(initialTagNames.get(i))) {
                return true;
            }
        }

        return false;
    }


    private void aggiornaDatiProfilo(TextBox bioField, TextBox emailField, Button salvaDati, Label resultMessage) {
        Utente updatedUser = new Utente();

        updatedUser.setEmail(emailField.getText().trim());
        updatedUser.setBio(bioField.getText().trim());
        updatedUser.replaceTag(new ArrayList<>(competenzeModificate));

        personalizationService.aggiornaDatiProfilo(updatedUser, new AsyncCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean success) {
                if (Boolean.TRUE.equals(success)) {
                    resultMessage.setText("Profilo modificato con successo!");
                    App.clearFormListener();
                    App.navigate("home");
                } else {
                    salvaDati.setEnabled(true);
                    resultMessage.setText("Errore durante la modifica del profilo");
                }
            }

            @Override
            public void onFailure(Throwable caught) {
                salvaDati.setEnabled(true);
                resultMessage.setText("Errore di comunicazione con il server");
            }
        });

    }


    /**
     * Mostra le competenze dell'utente e permette
     * di modificarle o eliminarle.
     */
    private void mostraCompetenze(VerticalPanel panel) {

        panel.clear();

        for (Tag competenza : competenzeModificate) {

            HorizontalPanel row = new HorizontalPanel();
            row.setSpacing(10);

            TextBox nomeField = new TextBox();
            nomeField.setText(competenza.getName());

            Button eliminaButton = new Button("Elimina");

            // Modifica il nome
            nomeField.addKeyUpHandler(event -> {
                competenza.setName(nomeField.getText().trim());
            });

            // Elimina la competenza dalla lista temporanea
            eliminaButton.addClickHandler(event -> {
                competenzeModificate.remove(competenza);
                mostraCompetenze(panel);
            });

            row.add(nomeField);
            row.add(eliminaButton);

            panel.add(row);
        }
    }

    /**
     * Verifica che non ci sono due competenze con lo stesso nome
     */
    private boolean competenzaEsistente(String nome, List<Tag> competenze) {
        for (Tag c : competenze) {
            if (c.getName() != null && c.getName().trim().equalsIgnoreCase(nome.trim())) {
                return true;
            }
        }

        return false;
    }


    public void mostra() {
        RootPanel.get().clear();

        HTML title = new HTML("<h1>Pagina delle Modifiche</h1>");
        HTML subtitle = new HTML("<h3>Per modificare il profilo, per favore riempire / scrivere i campi che vuoi cambiare.</h3>");

        Label resultMessage = new Label();

        // Campi del form
        Label emailDescription = new Label("E mail:");
        TextBox emailField = new TextBox();

        Label bioDescription = new Label("La biografia");
        bioField = new TextBox();

        Label fotoDescription = new Label("Clicchi per scegliere / modificare una foto");
        FileUpload fotoUpload = new FileUpload();
        fotoUpload.setName("foto");
        fotoUpload.getElement().setAttribute("accept", "image/png,image/jpeg,image/gif,image/webp");

        // Il FileUpload va dentro un FormPanel per essere inviato come multipart/form-data
        FormPanel fotoForm = new FormPanel();
        fotoForm.setEncoding(FormPanel.ENCODING_MULTIPART);
        fotoForm.setMethod(FormPanel.METHOD_POST);
        fotoForm.setAction(GWT.getModuleBaseURL() + "upload-photo");
        fotoForm.setWidget(fotoUpload);

        Label existingCompetenzaDescription = new Label("Le tue competenze:");
        VerticalPanel existingCompetenzePanel = new VerticalPanel();
        existingCompetenzePanel.setSpacing(10);


        Label competenzeDescription = new Label("Aggiungere una competenza alla volta");
        TextBox competenzaName = new TextBox();
        TextBox competenzaDescription = new TextBox();
        Button addCompetenza = new Button("Aggiungi competenza");
        Label competenzaError = new Label();

        Button salvaDati = new Button("Salva e torna in home");


        authService.currentUser(new AsyncCallback<Utente>() {


            @Override
            public void onSuccess(Utente user) {
                emailField.setText(user.getEmail());

                initialBio = user.getBio() == null ? "" : user.getBio();
                bioField.setText(initialBio);

                competenzeModificate.clear();
                initialTagNames.clear();

                if (user.getTag() != null) {
                    for (Tag tag : user.getTag()) {
                        competenzeModificate.add(new Tag(tag.getName()));
                        initialTagNames.add(tag.getName());
                    }
                }

                mostraCompetenze(existingCompetenzePanel);

                App.setFormListener(ModifyProfileGUI.this);
            }


            @Override
            public void onFailure(Throwable caught) {
                resultMessage.setText("Errore nel caricamento del profilo, riprova piu' tardi");
            }
        });

        // Dopo l'upload (se la foto c'è) il form notifica l'esito: solo allora si invia il resto
        fotoForm.addSubmitCompleteHandler(event -> {
            String results = event.getResults();
            if (results != null && results.contains("UPLOAD_SUCCESS")) {
                aggiornaDatiProfilo(bioField, emailField, salvaDati, resultMessage);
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
                aggiornaDatiProfilo(bioField, emailField, salvaDati, resultMessage); // nessuna foto scelta
            }
        });

        //Logica del addCompetenza
        addCompetenza.addClickHandler(event -> {
            String name = competenzaName.getText().trim();
            String description = competenzaDescription.getText().trim();

            if (name.isEmpty() || description.isEmpty()) {
                competenzaError.setText("Entrambi campi devono essere riempiti");
            } else {
                //Controllo per duplicati
                if (competenzaEsistente(name, competenzeModificate)) {
                    competenzaError.setText("Hai già una competenza con questo nome");
                    return;
                }

                Tag competenza = new Tag(name);
                competenzeModificate.add(competenza);
                mostraCompetenze(existingCompetenzePanel);

                competenzaName.setText("");
                competenzaError.setText("");
            }
        });


        //Pannello principale della pagina
        VerticalPanel mainPanel = new VerticalPanel();
        mainPanel.setSpacing(10);

        mainPanel.add(title);
        mainPanel.add(subtitle);

        mainPanel.add(emailDescription);
        mainPanel.add(emailField);

        mainPanel.add(bioDescription);
        mainPanel.add(bioField);

        mainPanel.add(fotoDescription);
        mainPanel.add(fotoForm);

        mainPanel.add(existingCompetenzaDescription);
        mainPanel.add(existingCompetenzePanel);

        mainPanel.add(competenzeDescription);
        mainPanel.add(competenzaName);
        mainPanel.add(addCompetenza);
        mainPanel.add(competenzaError);

        mainPanel.add(salvaDati);
        mainPanel.add(resultMessage);

        RootPanel.get().add(mainPanel);

    }
}


