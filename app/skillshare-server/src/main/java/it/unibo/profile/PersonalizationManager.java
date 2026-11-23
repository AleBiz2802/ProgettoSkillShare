package it.unibo.profile;

import java.util.ArrayList;
import java.util.List;

import it.unibo.DatabaseCore;
import it.unibo.adv.AdvRepository;
import it.unibo.adv.Advert;
import it.unibo.skill.Tag;
import it.unibo.skill.TagError;
import it.unibo.skill.TagException;
import it.unibo.skill.TagRepository;
import it.unibo.skill.TagValidator;

public class PersonalizationManager {

    private final UserAuthRepository userRepository;
    private final TagRepository tagRepository;
    private final AdvRepository advRepository;

    public PersonalizationManager(UserAuthRepository userRepository, TagRepository tagRepository, AdvRepository advRepository) {

        this.userRepository = userRepository;
        this.tagRepository = tagRepository;
        this.advRepository = advRepository;
    }

    /**
     * Imposta una nuova foto profilo.
     *
     * @param email    email dell'utente
     * @param fileName nome del nuovo file
     * @return il nome della foto precedente
     * @throws AuthException se l'utente non esiste
     */
    public String setPhoto(String email, String fileName) throws AuthException {

        Utente profile = userRepository.getProfile(email);

        if (profile == null) {
            throw new AuthException(AuthError.NOT_AUTHENTICATED);
        }

        return userRepository.setPhoto(email, fileName);
    }

    /**
     * Rimuove la foto profilo.
     *
     * @param email email dell'utente
     * @return il nome della foto precedente
     * @throws AuthException se l'utente non esiste
     */
    public String removePhoto(String email) throws AuthException {

        Utente profile = userRepository.getProfile(email);

        if (profile == null) {
            throw new AuthException(AuthError.NOT_AUTHENTICATED);
        }

        return userRepository.removePhoto(email);
    }

    /**
     * Aggiorna la biografia e i tag del profilo utente.
     *
     * @param email email dell'utente autenticato
     * @param bio   nuova biografia
     * @param tags  nuovi tag del profilo
     * @return il profilo aggiornato
     * @throws AuthException    se l'utente non esiste
     * @throws ProfileException se i dati del profilo non sono validi
     * @throws TagException     se un tag non è valido o se un tag rimosso
     *                          è utilizzato in un annuncio dell'utente
     * @implNote Il controllo dei tag rimossi e il salvataggio
     * avvengono nella stessa transazione.
     */
    public Utente updateProfile(String email, String bio, List<Tag> tags) throws AuthException, ProfileException, TagException {

        if (userRepository.getProfile(email) == null) {
            throw new AuthException(AuthError.NOT_AUTHENTICATED);
        }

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
            for (int j = i + 1; j < tagsToCheck.size(); j++) {

                if (TagValidator.areEquivalent(tagsToCheck.get(i).getName(), tagsToCheck.get(j).getName())) {

                    throw new ProfileException(ProfileError.DUPLICATE_TAGS);
                }
            }
        }

        return DatabaseCore.<Utente, TagException, AuthException>callInTransaction(() -> {

            Utente profile = userRepository.getProfile(email);

            if (profile == null) {
                throw new AuthException(AuthError.NOT_AUTHENTICATED);
            }

            List<Tag> originalTags = profile.getTag();

            if (originalTags == null) {
                originalTags = List.of();
            }

            for (Tag originalTag : originalTags) {

                boolean stillPresent = tagsToCheck.stream().anyMatch(tag -> TagValidator.areEquivalent(originalTag.getName(), tag.getName()));

                if (!stillPresent && !getAdvertsUsingTag(originalTag, profile.getUsername()).isEmpty()) {

                    throw new TagException(TagError.USED_IN_ANNOUNCEMENT);
                }
            }

            List<Tag> savedTags = new ArrayList<>();

            for (Tag tag : tagsToCheck) {
                savedTags.add(tagRepository.findOrCreateWithoutCommit(tag.getName()));
            }

            Utente updated = userRepository.updateProfileWithoutCommit(email, bio, savedTags);

            if (updated == null) {
                throw new AuthException(AuthError.NOT_AUTHENTICATED);
            }

            return updated;
        });
    }

    /**
     * Restituisce gli identificativi degli annunci di un utente
     * che utilizzano il tag.
     *
     * @param tag      tag da cercare
     * @param username username dell'autore
     * @return gli identificativi degli annunci che utilizzano il tag
     */
    public List<String> getAdvertsUsingTag(Tag tag, String username) throws AuthException {

        List<Advert> adverts = advRepository.getAdvertsUsingTag(tag, username);
        List<String> advertIds = new ArrayList<>();

        for (Advert advert : adverts) {
            advertIds.add(advert.getId());
        }

        return advertIds;
    }
}
