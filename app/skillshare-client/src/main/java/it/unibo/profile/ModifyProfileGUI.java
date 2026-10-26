package it.unibo.profile;

import java.util.ArrayList;
import java.util.List;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.*;

import it.unibo.App;

import it.unibo.skill.Competenza;


/** Gestisce la schermata di aggiungere i campi personalizzati
     * <p>
     * La classe si occupa della creazione del form, dell'aggiornamento dei campi al lato client
     * e dell'invio della richiesta di aggiornamento al server tramite authService
     * </p>
     * @Implnotes Foto viene spedito al server con {@link PhotoUploadServlet} mentre la bio e le competenze attraverso il {@link authService}.
     * This decision is made because the service cannot transfer a file to the server
     */
public class ModifyProfileGUI {
    private final PersonalizationServiceAsync personalizationService =GWT.create(PersonalizationService.class);
    private final AuthServiceAsync authService = GWT.create(AuthService.class);
    private List<Competenza> competenzeModificate = new ArrayList<>();


    private void aggiornaDatiProfilo(TextBox bioField, TextBox emailField, Button salvaDati, Label resultMessage) {
    Utente updatedUser = new Utente();

    updatedUser.setEmail(emailField.getText().trim());
    updatedUser.setBio(bioField.getText().trim());
    updatedUser.replaceCompetenze(new ArrayList<>(competenzeModificate));

    personalizationService.aggiornaDatiProfilo(updatedUser,new AsyncCallback<Boolean>(){
        @Override
        public void onSuccess(Boolean success){
            if (Boolean.TRUE.equals(success)) {
                resultMessage.setText("Profilo modificato con successo!");
                App.navigate("home");
            }
            else{
                salvaDati.setEnabled(true);
                resultMessage.setText("Errore durante la modifica del profilo");
            }
            }
             @Override
            public void onFailure(Throwable caught) {
                salvaDati.setEnabled(true);
                resultMessage.setText(
                    "Errore di comunicazione con il server"
                );
            }
    });
    
    }

    
    /**
     * Mostra le competenze dell'utente e permette
     * di modificarle o eliminarle.
     */
    private void mostraCompetenze(VerticalPanel panel) {

        panel.clear();

        for (Competenza competenza : competenzeModificate) {

            HorizontalPanel row = new HorizontalPanel();
            row.setSpacing(10);

            TextBox nomeField = new TextBox();
            nomeField.setText(competenza.getNome());

            TextBox descrizioneField = new TextBox();
            descrizioneField.setText(competenza.getDescrizione());

            Button eliminaButton = new Button("Elimina");

            // Modifica il nome
            nomeField.addValueChangeHandler(event -> {
                competenza.setNome(event.getValue().trim());
            });

            // Modifica la descrizione
            descrizioneField.addValueChangeHandler(event -> {
                competenza.setDescrizione(event.getValue().trim());
            });

            // Elimina la competenza dalla lista temporanea
            eliminaButton.addClickHandler(event -> {
                competenzeModificate.remove(competenza);
                mostraCompetenze(panel);
            });

            row.add(nomeField);
            row.add(descrizioneField);
            row.add(eliminaButton);

            panel.add(row);
        }
    }

    /** Verifica che non ci sono due competenze con lo stesso nome */
    private boolean competenzaEsistente(String nome,List<Competenza> competenze) {
        for (Competenza c : competenze) {
            if (c.getNome() != null &&
                c.getNome().trim().equalsIgnoreCase(nome.trim())) {
                return true;
            }
        }

        return false;
    }


    public void mostra(){
        RootPanel.get().clear();

        HTML title = new HTML("<h1>Pagina delle Modifiche</h1>");
        HTML subtitle = new HTML("<h3>Per modificare il profilo, per favore riempire / scrivere i campi che vuoi cambiare.</h3>");

        Label resultMessage = new Label();

        // Campi del form
        Label emailDescription = new Label("E mail:");
        TextBox emailField = new TextBox();

        Label bioDescription = new Label("La biografia");
        TextBox bioField = new TextBox();

        Label fotoDescription = new Label("Clicchi per scegliere / modificare una foto");
        FileUpload fotoUpload = new FileUpload();
        fotoUpload.setName("foto");
        fotoUpload.getElement().setAttribute( "accept", "image/png,image/jpeg,image/gif,image/webp");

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
                bioField.setText( user.getBio() == null ? "" : user.getBio());
                competenzeModificate.clear();
                if (user.getCompetenze() != null) {
                    for (Competenza c : user.getCompetenze()) {
                        competenzeModificate.add(
                            new Competenza(
                                c.getNome(),
                                c.getDescrizione()
                            )
                        );
                    }
                }
                mostraCompetenze(existingCompetenzePanel);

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
                aggiornaDatiProfilo(bioField, emailField,salvaDati, resultMessage);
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
                aggiornaDatiProfilo(bioField, emailField,salvaDati, resultMessage); // nessuna foto scelta
            }
        });

        //Logica del addCompetenza
        addCompetenza.addClickHandler(event ->{
            String name = competenzaName.getText().trim();
            String description = competenzaDescription.getText().trim();

            if(name.isEmpty()||description.isEmpty()){
                competenzaError.setText("Entrambi campi devono essere riempiti");
            }
            else{
                //Controllo per duplicati
                if(competenzaEsistente(name,competenzeModificate)){
                    competenzaError.setText("Hai già una competenza con questo nome" );
                    return;
                }
                
                Competenza competenza = new Competenza(name, description);
                competenzeModificate.add(competenza);
                mostraCompetenze(existingCompetenzePanel);

                competenzaName.setText("");
                competenzaDescription.setText("");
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
        mainPanel.add(competenzaDescription);
        mainPanel.add(addCompetenza);
        mainPanel.add(competenzaError);

        mainPanel.add(salvaDati);
        mainPanel.add(resultMessage);

        RootPanel.get().add(mainPanel);
        
    }
}


