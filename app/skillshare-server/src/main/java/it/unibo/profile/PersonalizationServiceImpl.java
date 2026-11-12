package it.unibo.profile;

import java.util.List;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;

import it.unibo.skill.Tag;
import it.unibo.skill.TagException;
import it.unibo.skill.TagRepository;

public class PersonalizationServiceImpl extends RemoteServiceServlet implements PersonalizationService {

    private final PersonalizationManager personalizationManager;
    private final PhotoStorage photoStorage;
    private final UserAuthRepository userRepository;

    public PersonalizationServiceImpl() {

        this(new UserAuthRepository(), new TagRepository(), new PhotoStorage(PhotoStorage.defaultDir()));
    }

    private PersonalizationServiceImpl(UserAuthRepository userRepository, TagRepository tagRepository, PhotoStorage photoStorage) {

        this.personalizationManager = new PersonalizationManager(userRepository, tagRepository);

        this.userRepository = userRepository;
        this.photoStorage = photoStorage;
    }

    /**
     * Costruttore per i test esistenti.
     *
     * @param personalizationManager manager da utilizzare
     */
    PersonalizationServiceImpl(PersonalizationManager personalizationManager) {
        this(personalizationManager, new UserAuthRepository(), new PhotoStorage(PhotoStorage.defaultDir()));
    }

    /**
     * Costruttore per test.
     *
     * @param personalizationManager manager da utilizzare
     * @param userRepository         repository degli utenti
     * @param photoStorage           storage delle immagini
     */
    PersonalizationServiceImpl(PersonalizationManager personalizationManager, UserAuthRepository userRepository, PhotoStorage photoStorage) {

        this.personalizationManager = personalizationManager;
        this.userRepository = userRepository;
        this.photoStorage = photoStorage;
    }

    /**
     * Aggiorna la biografia e i tag dell'utente autenticato.
     */
    @Override
    public Utente updateProfile(String bio, List<Tag> tags) throws AuthException, ProfileException, TagException {

        String email = UserSession.getEmail(getThreadLocalRequest());

        return personalizationManager.updateProfile(email, bio, tags);
    }

    /**
     * Rimuove la foto profilo dell'utente autenticato
     * ed elimina il file precedente dal server.
     */
    @Override
    public Utente removePhoto() throws AuthException, ProfileException, TagException {

        String email = UserSession.getEmail(getThreadLocalRequest());

        String oldPhoto = personalizationManager.removePhoto(email);

        if (oldPhoto != null && !oldPhoto.isEmpty()) {
            photoStorage.delete(oldPhoto);
        }

        return userRepository.getProfile(email);
    }
}
