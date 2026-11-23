package it.unibo.profile;

import java.util.List;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;

import it.unibo.adv.AdvRepository;
import it.unibo.skill.Tag;
import it.unibo.skill.TagException;
import it.unibo.skill.TagRepository;

public class PersonalizationServiceImpl extends RemoteServiceServlet implements PersonalizationService {

    private final PersonalizationManager personalizationManager;
    private final PhotoStorage photoStorage;
    private final UserAuthRepository userRepository;
    private final AdvRepository advRepository;

    public PersonalizationServiceImpl() {

        this(new UserAuthRepository(), new TagRepository(), new PhotoStorage(PhotoStorage.defaultDir()), new AdvRepository());
    }

    private PersonalizationServiceImpl(UserAuthRepository userRepository, TagRepository tagRepository, PhotoStorage photoStorage,AdvRepository advRepository) {

        this.personalizationManager = new PersonalizationManager(userRepository, tagRepository,advRepository);

        this.userRepository = userRepository;
        this.photoStorage = photoStorage;
        this.advRepository = advRepository;
    }

    /**
     * Costruttore per i test esistenti.
     *
     * @param personalizationManager manager da utilizzare
     */
    PersonalizationServiceImpl(PersonalizationManager personalizationManager) {
        this(personalizationManager, new UserAuthRepository(), new PhotoStorage(PhotoStorage.defaultDir()), new AdvRepository());
    }

    /**
     * Costruttore per test.
     *
     * @param personalizationManager manager da utilizzare
     * @param userRepository         repository degli utenti
     * @param photoStorage           storage delle immagini
     */
    PersonalizationServiceImpl(PersonalizationManager personalizationManager, UserAuthRepository userRepository, PhotoStorage photoStorage,AdvRepository advRepository) {

        this.personalizationManager = personalizationManager;
        this.userRepository = userRepository;
        this.photoStorage = photoStorage;
        this.advRepository = advRepository;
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

    @Override
    public List<String> getAdvertsUsingTag(Tag tag) throws AuthException {

        String email = UserSession.getEmail(getThreadLocalRequest());
        Utente user = userRepository.requireProfile(email);

        return personalizationManager.getAdvertsUsingTag(tag, user.getUsername());
    }
}
