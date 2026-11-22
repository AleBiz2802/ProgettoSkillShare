package it.unibo.profile;

import java.util.ArrayList;
import java.util.List;

import it.unibo.skill.Tag;
import it.unibo.skill.TagError;
import it.unibo.skill.TagException;
import it.unibo.skill.TagRepository;
import it.unibo.skill.TagValidator;
import it.unibo.DatabaseCore;

public class PersonalizationManager {

    private final UserAuthRepository userRepository;
    private final TagRepository tagRepository;

    public PersonalizationManager(UserAuthRepository userRepository, TagRepository tagRepository) {

        this.userRepository = userRepository;
        this.tagRepository = tagRepository;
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
     * @throws TagException     se uno dei tag non è valido
     */
    public Utente updateProfile(String email, String bio, List<Tag> tags) throws AuthException, ProfileException, TagException {

        Utente profile = userRepository.getProfile(email);

        if (profile == null) {
            throw new AuthException(AuthError.NOT_AUTHENTICATED);
        }

        ProfileError bioError = ProfileValidator.validateBio(bio);

        if (bioError != null) {
            throw new ProfileException(bioError);
        }

        List<Tag> tagsToCheck;

        if (tags == null) {
            tagsToCheck = List.of();
        } else {
            tagsToCheck = tags;
        }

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


}