package it.unibo.form;

import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.HasHorizontalAlignment;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.Widget;

/**
 * Campo di un modulo con <i>etichetta</i>, <i>suggerimento facoltativo</i>,
 * <i>contenuto</i> ed <i>errori</i> mostrati sotto il contenuto.
 */
public class FieldSection extends FlowPanel{
    private final ErrorList errors = new ErrorList();
    private Label hintLabel;

    /**
     * Costruisce un campo senza suggerimento.
     * @param caption etichetta del campo
     * @param content widget con cui l'utente inserisce il valore
     */
    public FieldSection(String caption, Widget content){
        this(caption, content, null);
    }

    /**
     * Costruisce un campo.
     * @param caption etichetta del campo
     * @param content widget con cui l'utente inserisce il valore
     * @param hint    suggerimento mostrato sotto il contenuto; {@code null} per nessun suggerimento
     */
    public FieldSection(String caption, Widget content, String hint){
        setStyleName("form-field");
        Label captionLabel = new Label(caption);
        captionLabel.setStyleName("form-field-caption");
        add(captionLabel);
        FlowPanel field = new FlowPanel();
        field.setStyleName("form-field-body");
        field.add(content);
        add(field);
        setHint(hint);
        add(errors);
    }

    /**
     * Dispone l'etichetta a sinistra del contenuto, con suggerimento ed errori allineati sotto il contenuto;
     * se manca lo spazio il contenuto va a capo sotto l'etichetta.
     * @return questo campo
     */
    public FieldSection inline(){
        addStyleName("form-field-inline");
        return this;
    }

    /**
     * Allinea orizzontalmente il testo del campo: l'etichetta, il contenuto in linea (ad esempio i chip dei tag), il
     * suggerimento e gli errori. Per default non imposta nulla e vale l'allineamento della pagina (a sinistra).
     * @param alignment {@link HasHorizontalAlignment#ALIGN_LEFT}, {@link HasHorizontalAlignment#ALIGN_CENTER} o
     *                  {@link HasHorizontalAlignment#ALIGN_RIGHT}
     */
    public void setHorizontalAlignment(HasHorizontalAlignment.HorizontalAlignmentConstant alignment){
        getElement().getStyle().setProperty("textAlign", alignment.getTextAlignString());
    }

    /**
     * Sostituisce il suggerimento mostrato sotto il contenuto.
     * @param hint il nuovo suggerimento; {@code null} per toglierlo
     */
    public void setHint(String hint){
        if (hint == null){
            if (hintLabel != null){
                remove(hintLabel);
                hintLabel = null;
            }
            return;
        }
        if (hintLabel == null){
            hintLabel = new Label();
            hintLabel.setStyleName("form-field-hint");
            insert(hintLabel, 2);
        }
        hintLabel.setText(hint);
    }

    /**
     * Segna il campo come non valido e aggiunge il messaggio sotto il contenuto.
     * @param message il messaggio da mostrare
     */
    public void showError(String message){
        addStyleName("form-field-invalid");
        errors.show(message);
    }

    /** Toglie gli errori mostrati e il segno di campo non valido. */
    public void clearErrors(){
        removeStyleName("form-field-invalid");
        errors.clear();
    }
}
