package it.unibo.profile;

import java.util.List;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;

import it.unibo.skill.Tag;
import it.unibo.skill.TagException;
import it.unibo.skill.TagRepository;

public class PersonalizationServiceImpl extends RemoteServiceServlet implements PersonalizationService {

    private final PersonalizationManager personalizationManager;

    public PersonalizationServiceImpl() {
        UserAuthRepository userRepository = new UserAuthRepository();

        this.personalizationManager = new PersonalizationManager(userRepository, new TagRepository());
    }

    /**
     * Costruttore per test.
     *
     * @param personalizationManager manager da utilizzare
     */
    PersonalizationServiceImpl(PersonalizationManager personalizationManager) {

        this.personalizationManager = personalizationManager;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Utente updateProfile(String bio, List<Tag> tags) throws AuthException, ProfileException, TagException {

        String email = UserSession.getEmail(getThreadLocalRequest());

        return personalizationManager.updateProfile(email, bio, tags);
    }
}