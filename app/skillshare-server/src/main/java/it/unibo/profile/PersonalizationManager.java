package it.unibo.profile;

import it.unibo.adv.AdvRepository;
import it.unibo.adv.Advert;
import it.unibo.database.TransactionRunner;
import it.unibo.skill.*;

import java.util.ArrayList;
import java.util.List;

public class PersonalizationManager {
    private final UserRepository userRepository;
    private final TagRepository tagRepository;
    private final AdvRepository advRepository;
    private final TransactionRunner transactions;

    public PersonalizationManager(UserRepository userRepository, TagRepository tagRepository, AdvRepository advRepository, TransactionRunner transactions) {
        this.userRepository = userRepository;
        this.tagRepository = tagRepository;
        this.advRepository = advRepository;
        this.transactions = transactions;
    }

    /**
     * Imposta una nuova foto profilo.
     * @param email    email dell'utente
     * @param fileName nome del nuovo file
     * @return il nome della foto precedente
     * @throws AuthException se l'utente non esiste
     */
    public String setPhoto(String email, String fileName) throws AuthException {
        userRepository.requireProfile(email);
        return transactions.call(() -> userRepository.setPhoto(email, fileName));
    }

    /**
     * Rimuove la foto profilo.
     * @param email email dell'utente
     * @return il nome della foto precedente
     * @throws AuthException se l'utente non esiste
     */
    public String removePhoto(String email) throws AuthException {
        userRepository.requireProfile(email);
        return transactions.call(() -> userRepository.removePhoto(email));
    }

    /**
     * Aggiorna la biografia e i tag del profilo utente.
     * @param email email dell'utente autenticato
     * @param bio   nuova biografia
     * @param tags  nuovi tag del profilo
     * @return il profilo aggiornato
     * @throws AuthException    se l'utente non esiste
     * @throws ProfileException se i dati del profilo non sono validi
     * @throws TagException     se uno dei tag non è valido oppure si rimuove un tag usato in un annuncio dell'utente
     * @implNote I controlli sul formato precedono la transazione. <br> Nella transazione vengono letti profilo e
     * annunci per verificare i tag rimossi, si creano i tag nuovi nel catalogo e si aggiorna il profilo. <br> Se
     * l'aggiornamento fallisce non resta alcun tag nuovo
     */
    public User updateProfile(String email, String bio, List<Tag> tags) throws AuthException, ProfileException, TagException {
        userRepository.requireProfile(email);
        ProfileError bioError = ProfileValidator.validateBio(bio);
        if (bioError != null) {
            throw new ProfileException(bioError);
        }
        List<Tag> tagsToCheck = tags == null ? List.of() : tags;

        for (Tag tag : tagsToCheck) {
            if (tag == null) {
                throw new TagException(TagError.TOO_SHORT);
            }
            TagError tagError = TagValidator.validate(tag.getName());
            if (tagError != null) {
                throw new TagException(tagError);
            }
        }
        for (int i = 0; i < tagsToCheck.size(); i++) {
            if (TagValidator.findEquivalent(tagsToCheck.subList(i + 1, tagsToCheck.size()), tagsToCheck.get(i)
                    .getName()) != null) {
                throw new ProfileException(ProfileError.DUPLICATE_TAGS);
            }
        }
        return transactions.<User,TagException,AuthException>call(() -> {
            User profile = userRepository.requireProfile(email);
            List<Tag> originalTags = profile.getTag();
            if (originalTags == null) {
                originalTags = List.of();
            }
            for (Tag originalTag : originalTags) {
                if (TagValidator.findEquivalent(tagsToCheck, originalTag.getName()) == null && !getAdvertsUsingTag(originalTag, profile.getUsername()).isEmpty()) {
                    throw new TagException(TagError.USED_IN_ANNOUNCEMENT);
                }
            }
            List<Tag> savedTags = new ArrayList<>();
            for (Tag tag : tagsToCheck) {
                savedTags.add(tagRepository.findOrCreate(tag.getName()));
            }
            User updated = userRepository.updateProfile(email, bio, savedTags);
            if (updated == null) {
                throw new AuthException(AuthError.NOT_AUTHENTICATED);
            }
            return updated;
        });
    }

    /**
     * Restituisce i titoli degli annunci di un utente che utilizzano il tag.
     * @param tag      tag da cercare
     * @param username username dell'autore
     * @return la lista dei titoli degli annunci dell'utente che utilizzano il tag
     */
    public List<String> getAdvertsUsingTag(Tag tag, String username) {
        List<Advert> adverts = advRepository.getAdvertsUsingTag(tag, username);
        List<String> advertTitles = new ArrayList<>();
        for (Advert advert : adverts) {
            advertTitles.add(advert.getTitle());
        }
        return advertTitles;
    }
}