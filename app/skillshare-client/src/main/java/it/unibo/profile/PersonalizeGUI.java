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
     * e dell'invio della richiesta di aggiornamento al server tramite PersonalizationService
     * </p>
     * @Implnotes Foto viene spedito al server con {@link PhotoUploadServlet} mentre la bio e le competenze attraverso il {@link PersonalizationService}.
     * This decision is made because the service cannot transfer a file to the server
     */
public class PersonalizeGUI {
    private final PersonalizationServiceAsync personalizationService = GWT.create(PersonalizationService.class);
    private List<Competenza> tempCompetenze = new ArrayList<Competenza>();

    private void inviaDatiProfilo(TextBox bioField, Button salvaDati, Label resultMessage) {
    Utente updatedUser = new Utente();

    String bio = bioField.getText().trim();
    if (!bio.isEmpty()) {
        updatedUser.setBio(bio);
    }
    for (Competenza competenza : tempCompetenze) {
        updatedUser.setCompetenza(competenza);
    }
    personalizationService.aggiornaUtente(updatedUser, new AsyncCallback<Boolean>() {  
            @Override
            public void onSuccess(Boolean success) {
                if (Boolean.TRUE.equals(success)) {
                    resultMessage.setText("Modifiche effettuate con successo!");
                    App.navigate("home");
                } else {
                    salvaDati.setEnabled(true);
                    resultMessage.setText("Si e' verificata un errore, riprova piu' tardi");
                }
            }

            @Override
            public void onFailure(Throwable caught) {
                salvaDati.setEnabled(true);
                resultMessage.setText("Si e' verificata un errore, riprova piu' tardi");
            }
        });
    }
    /** Verifica che non ci sono due competenze con lo stesso nome */
    public boolean competenzaEsistente(String nome,List<Competenza> competenze) {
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
        fotoUpload.getElement().setAttribute( "accept", "image/png,image/jpeg,image/gif,image/webp");
        

        // Il FileUpload va dentro un FormPanel per essere inviato come multipart/form-data
        FormPanel fotoForm = new FormPanel();
        fotoForm.setEncoding(FormPanel.ENCODING_MULTIPART);
        fotoForm.setMethod(FormPanel.METHOD_POST);
        fotoForm.setAction(GWT.getModuleBaseURL() + "upload-photo");
        fotoForm.setWidget(fotoUpload);

        Label competenzeDescription = new Label("Aggiungere una competenza alla volta");
        TextBox competenzaName = new TextBox();
        TextBox competenzaDescription = new TextBox();
        Button addCompetenza = new Button("Aggiungi competenza");
        Label competenzaError = new Label();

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

        //Logica del addCompetenza
        addCompetenza.addClickHandler(event ->{
            String name = competenzaName.getText().trim();
            String description = competenzaDescription.getText().trim();

            if(name.isEmpty()||description.isEmpty()){
                competenzaError.setText("Entrambi campi devono essere riempiti");
            }
            else if(competenzaEsistente(name, tempCompetenze)){
                competenzaError.setText("Hai già aggiunto una competenza con questo nome");
            }
            else{
                Competenza competenza = new Competenza(name, description);
                tempCompetenze.add(competenza);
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
        mainPanel.add(infoText);

        mainPanel.add(bioDescription);
        mainPanel.add(bioField);

        mainPanel.add(fotoDescription);
        mainPanel.add(fotoForm);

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


