package it.unibo.review;

import java.util.List;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.StyleInjector;
import com.google.gwt.i18n.client.NumberFormat;
import com.google.gwt.user.client.ui.*;

import it.unibo.AppCallback;

public class ReviewPanel extends Composite {
    static {
            StyleInjector.inject(ReviewResources.INSTANCE.css().getText());
    }

    private final String advertId;

    private final ReviewServiceAsync reviewService = GWT.create(ReviewService.class);
    
    private final FlowPanel panel = new FlowPanel();

    /** Mostra le recensioni associate all'annuncio. */
    private void renderReviews(List<Review> reviews) {

        for (Review review : reviews) {
            FlowPanel reviewCard = new FlowPanel();
            reviewCard.setStyleName("review-card");

            Label author = new Label("Utente anonimo");
            author.setStyleName("review-author");

            Label rating = new Label(review.getRating() + "/10");
            rating.setStyleName(
                review.getRating() > 5
                    ? "review-positive"
                    : "review-negative"
            );

            Label comment = new Label(review.getComment());
            comment.setStyleName("review-card-comment");

            reviewCard.add(author);
            reviewCard.add(rating);
            reviewCard.add(comment);

            panel.add(reviewCard);
        }
    }

    /** Carica le recensioni associate all'annuncio. */
    private void loadReviews() {

        Label loading = new Label("Caricamento commenti...");
        panel.add(loading);

        reviewService.getReviewsByAdvert(
            advertId, new AppCallback<List<Review>>() {

            @Override
            public void onSuccess(List<Review> result) {
                if (isOutdated()) {
                    return;
                }

                panel.remove(loading);
                renderReviews(result);
            }

            @Override
            protected void onError(Throwable caught) {
                panel.remove(loading);

                panel.add(new Label(
                    "Impossibile caricare le recensioni."
                ));
            }
        });
    }

   /** Mostra le statistiche relative all'annuncio. */
    private void renderStatistics(ReviewStatistics statistics) {

        Label average = new Label("Valutazione media: "+ NumberFormat.getFormat("0.0").format(statistics.getAvgRating())+ "/10");

        Label positive = new Label("+ " + statistics.getPositiveCount() + " recensioni positive");

        Label negative = new Label("− " + statistics.getNegativeCount() + " recensioni negative");

        average.setStyleName("review-average");
        positive.setStyleName("review-positive");
        negative.setStyleName("review-negative");

        panel.add(average);
        panel.add(positive);
        panel.add(negative);
    }

    /** Carica le statistiche relative all'annuncio. */
    private void loadStatistics() {

        Label loading = new Label("Caricamento recensioni...");
        panel.add(loading);

        reviewService.getReviewStatistics(
            advertId, new AppCallback<ReviewStatistics>() {

            @Override
            public void onSuccess(ReviewStatistics result) {
                if (isOutdated()) {
                    return;
                }

                panel.remove(loading);

                if (result.getPositiveCount()
                        + result.getNegativeCount() == 0) {

                    panel.add(new Label(
                        "Non sono ancora presenti recensioni per questo annuncio."
                    ));

                    return;
                }

                renderStatistics(result);
                loadReviews();
            }

            @Override
            protected void onError(Throwable caught) {
                panel.remove(loading);

                panel.add(new Label(
                    "Impossibile caricare le statistiche."
                ));
            }
        });
    }

    public ReviewPanel(String advertId) {
        this.advertId = advertId;

        panel.setStyleName("review-panel");

        Label title = new Label("Statistiche e recensioni");
        title.setStyleName("review-title");

        panel.add(title);

        initWidget(panel);

        loadStatistics();
    }
    
}
