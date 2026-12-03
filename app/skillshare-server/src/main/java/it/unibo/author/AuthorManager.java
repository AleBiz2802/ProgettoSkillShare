package it.unibo.author;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import it.unibo.adv.AdvArchiveInterface;
import it.unibo.adv.AdvInterface;
import it.unibo.adv.Advert;
import it.unibo.exchange.ExchangeHistoryEvent;
import it.unibo.exchange.ExchangeRequest;
import it.unibo.exchange.ExchangeRequestManager;
import it.unibo.exchange.ExchangeRequestRepository;
import it.unibo.profile.User;
import it.unibo.profile.UserRepository;
import it.unibo.review.Review;
import it.unibo.review.ReviewInterface;
import it.unibo.skill.Tag;

public class AuthorManager {
    private final UserRepository users;
    private final AdvInterface adverts;
    private final ReviewInterface reviews;
    private final ExchangeRequestRepository requests;
    private final AdvArchiveInterface archive;
    

    public AuthorManager(UserRepository users,AdvInterface adverts,ReviewInterface reviews,ExchangeRequestRepository requests,AdvArchiveInterface archive) {
        this.users = users;
        this.adverts = adverts;
        this.reviews = reviews;
        this.requests = requests;
        this.archive = archive;

    }

    public AuthorProfile getAuthorInfo(String username) throws AuthorException{
        User rawProfile = users.findByUsername(username);
        if (rawProfile == null) {
            throw new AuthorException(AuthorError.AUTHOR_NOT_FOUND);
        }
        AuthorProfile author = new AuthorProfile(rawProfile.getUsername(),rawProfile.getBio(), false, rawProfile.getTag());
        author.setHasPhoto(rawProfile.getPhoto() != null && !rawProfile.getPhoto().isBlank());

        author.setScore(calculateScore(username));

        return author;
    }

    private List<ExchangeRequest> getCompletedExchanges(String username)throws AuthorException {

        if (users.findByUsername(username) == null) {
            throw new AuthorException(AuthorError.AUTHOR_NOT_FOUND);
        }

        List<ExchangeRequest> completed = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (ExchangeRequest request :requests.findAcceptedRequestsByUser(username)) {

            if (username.equals(request.getTeacherUsername()) && !ExchangeRequestManager.isOpen(request, now)) {
                completed.add(request);
            }
        }

        return completed;
    }

    
    public List<ExchangeHistoryEvent> getExchangeHistory(String username) throws AuthorException{
        List<ExchangeHistoryEvent> history = new ArrayList<ExchangeHistoryEvent>();
        List <ExchangeRequest > requests = getCompletedExchanges(username);
        for (ExchangeRequest request:requests){
            Advert adv = archive.searchAnyAdvertById(request.getAdvertId());
            if (adv == null) {
                continue;
            }
            String title = adv.getTitle();
            List<Tag> skills = request.getOfferedSkills();
            ExchangeHistoryEvent historyItem = new ExchangeHistoryEvent(title,skills);
            history.add(historyItem);
        }
        return history;
    }

    /** Calcola il punteggio complessivo dell'autore.
     * @param username username dell'autore per cui calcolare il punteggio.
     * @return Il punteggio averaggio
     */
    /** Calcola il punteggio complessivo dell'autore. */
    private Double calculateScore(String username) {

        int positiveCount = 0;
        int negativeCount = 0;

        List<Advert> authorAdverts = archive.getAllAdvertsByAuthor(username);

        for (Advert adv : authorAdverts) {

            List<Review> reviewsOfAdvert =
                    reviews.getReviewsByAdvert(adv.getId());

            for (Review review : reviewsOfAdvert) {
                if (review.getRating() <= 5) {
                    negativeCount++;
                } else {
                    positiveCount++;
                }
            }
        }

        if (positiveCount == 0 && negativeCount == 0) {
            return null;
        }

        return (double) positiveCount / (positiveCount + negativeCount);
    }
    
}
