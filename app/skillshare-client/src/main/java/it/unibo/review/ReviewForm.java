package it.unibo.review;

import java.util.Date;
import java.util.List;

import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.ui.*;

import it.unibo.AppCallback;

import it.unibo.form.ErrorList;
import it.unibo.form.FieldSection;
import it.unibo.form.FormErrors;

/**
 * Modulo per la compilazione e l'invio
 * di una recensione associata a un annuncio.
 */
public class ReviewForm extends Composite {

    private final String advertId;

    private Integer selectedRating = null;

    private final Button[] ratingButtons = new Button[ReviewValidator.MAX_RATING - ReviewValidator.MIN_RATING + 1];

    private final TextArea commentArea = new TextArea();

    private final Label ratingLabel = new Label("Nessuna valutazione selezionata");

    private final Label characterCounter = new Label("0/500");

    private final Button submitButton = new Button("Invia recensione");

    private final Label successLabel = new Label();

    private final ReviewServiceAsync reviewService = GWT.create(ReviewService.class);

    private final FieldSection ratingField;
    private final FieldSection commentField;

    private final ErrorList generalErrors = new ErrorList();

    private final FormErrors<ReviewError> formErrors;

    private final String exchangeRequestId;



    /** Aggiorna la valutazione selezionata. */
    private void selectRating(int rating) {
        ratingField.clearErrors();
        selectedRating = rating;

        for (Button button : ratingButtons) {
            button.removeStyleName("review-rating-selected");
        }

        ratingButtons[rating - ReviewValidator.MIN_RATING]
            .addStyleName("review-rating-selected");

        ratingLabel.setText(
            "Valutazione selezionata: " + rating + "/10"
        );
    }

    /** Crea la sezione per la valutazione numerica. */
    private FlowPanel createRatingSection() {
        FlowPanel section = new FlowPanel();

        FlowPanel ratingPanel = new FlowPanel();
        ratingPanel.setStyleName("review-rating-panel");

        for (int i = ReviewValidator.MIN_RATING; i <= ReviewValidator.MAX_RATING; i++) {

            final int rating = i;

            Button button = new Button(String.valueOf(rating));
            button.setStyleName("review-rating-button");

            button.addClickHandler(event -> selectRating(rating));

            ratingButtons[i - ReviewValidator.MIN_RATING] = button;

            ratingPanel.add(button);
        }

        section.add(ratingPanel);
        section.add(ratingLabel);

        return section;
    }

    /** Crea la sezione per il commento testuale. */
    private FlowPanel createCommentSection() {
        FlowPanel section = new FlowPanel();

        commentArea.setStyleName("review-comment");
        commentArea.setVisibleLines(3);

        commentArea.getElement().setAttribute(
            "placeholder", "Racconta la tua esperienza..."
        );

        commentArea.getElement().setAttribute(
            "maxlength",
            String.valueOf(ReviewValidator.MAX_COMMENT_LENGTH)
        );

        commentArea.addKeyUpHandler(event ->
            characterCounter.setText(
                commentArea.getText().length()
                + "/" + ReviewValidator.MAX_COMMENT_LENGTH
            )
        );

        section.add(commentArea);
        section.add(characterCounter);

        return section;
    }
    /** Abilita o disabilita i campi del modulo. */
    private void setFormEnabled(boolean enabled) {
        for (Button button : ratingButtons) {
            button.setEnabled(enabled);
        }

        commentArea.setEnabled(enabled);
        submitButton.setEnabled(enabled);
    }

    /**
     * Valida i dati inseriti e invia la recensione
     * al server tramite il servizio RPC.
     */
    private void submitReview(){
        String comment = commentArea.getText();
        Date today = new Date(); 
        Review review = new Review(advertId,selectedRating,comment,today);
        List<ReviewError> errors = ReviewValidator.validate(review);
        formErrors.show(errors);
        if(!errors.isEmpty()){
            return;
        }
        setFormEnabled(false);
        submitButton.setText("Invio in corso...");
        reviewService.saveReview(review,exchangeRequestId,new AppCallback<Review>(){
            @Override
            public void onSuccess(Review result) {
                if (isOutdated()) {
                    return;
                }
                submitButton.setText("Recensione inviata");
                successLabel.setText("La recensione è stata pubblicata correttamente.");
                successLabel.setVisible(true);
            }

            @Override
            protected void onError(Throwable caught) {
                setFormEnabled(true);
                submitButton.setText("Invia recensione");

                if (caught instanceof ReviewException) {
                    ReviewException exception = (ReviewException) caught;
                    formErrors.show(exception.getErrors());
                } else {
                    generalErrors.show("Impossibile inviare la recensione. Riprovare più tardi.");
                }
            }

        });

    }

    public ReviewForm(String advertId,String exchangeRequestId) {
        
        this.advertId = advertId;
        this.exchangeRequestId = exchangeRequestId;


        FlowPanel form = new FlowPanel();
        form.setStyleName("review-form");

        ratingField = new FieldSection("Come valuti la prestazione?",createRatingSection());
        ratingLabel.setStyleName("review-rating-label");

        commentField = new FieldSection( "Commento",createCommentSection());

        commentArea.addKeyUpHandler(event -> commentField.clearErrors());

        formErrors = new FormErrors<>(generalErrors,error -> switch (error) {
            case RATING_MISSING, INVALID_RATING -> ratingField;
            case COMMENT_MISSING, COMMENT_TOO_LONG -> commentField;
            default -> null;
        },ReviewError::getMessage);

        submitButton.setStyleName("btn");
        submitButton.addStyleName("btn-primary");
        submitButton.addStyleName("review-submit-button");

        successLabel.setStyleName("review-success");
        successLabel.setVisible(false);

        Label anonymousLabel = new Label("La tua recensione sarà pubblicata in forma anonima.");
        anonymousLabel.setStyleName("review-anonymous");

        characterCounter.setStyleName("review-character-counter");

        

        form.add(ratingField);
        form.add(commentField);
        form.add(anonymousLabel);
        form.add(submitButton);
        form.add(generalErrors);
        form.add(successLabel);

        submitButton.addClickHandler(event -> submitReview());

        initWidget(form);
        
    }

    

   
}