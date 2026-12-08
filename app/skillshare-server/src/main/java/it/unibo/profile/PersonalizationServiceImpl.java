package it.unibo.profile;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;

import it.unibo.database.DatabaseTransactionRunner;
import it.unibo.adv.AdvRepository;
import it.unibo.exchange.ExchangeRequestRepository;
import it.unibo.skill.Tag;
import it.unibo.skill.TagException;
import it.unibo.skill.TagRepository;

import java.time.Clock;
import java.util.List;

public class PersonalizationServiceImpl extends RemoteServiceServlet implements PersonalizationService{
	private final PersonalizationManager personalizationManager;
	private final PhotoStorage photoStorage;
	private final UserRepository userRepository;

	public PersonalizationServiceImpl(){
		this(new UserRepository(), new TagRepository(), new PhotoStorage(PhotoStorage.defaultDir()), new AdvRepository());
	}

	private PersonalizationServiceImpl(UserRepository userRepository, TagRepository tagRepository, PhotoStorage photoStorage, AdvRepository advRepository){
		this.personalizationManager = new PersonalizationManager(userRepository, tagRepository, advRepository, new ExchangeRequestRepository(), new DatabaseTransactionRunner(), Clock.systemDefaultZone());
		this.userRepository = userRepository;
		this.photoStorage = photoStorage;
	}

	/**
	 * Costruttore per test.
	 * @param personalizationManager manager da utilizzare
	 * @param userRepository         repository degli utenti
	 * @param photoStorage           storage delle immagini
	 */
	PersonalizationServiceImpl(PersonalizationManager personalizationManager, UserRepository userRepository, PhotoStorage photoStorage){
		this.personalizationManager = personalizationManager;
		this.userRepository = userRepository;
		this.photoStorage = photoStorage;
	}

	/**
	 * Aggiorna la biografia e i tag dell'utente autenticato.
	 */
	@Override
	public User updateProfile(String bio, List<Tag> tags) throws AuthException, ProfileException, TagException{
		String email = UserSession.getEmail(getThreadLocalRequest());
		return personalizationManager.updateProfile(email, bio, tags);
	}

	/**
	 * Rimuove la foto profilo dell'utente autenticato
	 * ed elimina il file precedente dal server.
	 */
	@Override
	public User removePhoto() throws AuthException{
		String email = UserSession.getEmail(getThreadLocalRequest());
		String oldPhoto = personalizationManager.removePhoto(email);
		if (oldPhoto != null && !oldPhoto.isEmpty()) photoStorage.delete(oldPhoto);

		return userRepository.getProfile(email);
	}

	@Override
	public List<String> getAdvertsUsingTag(Tag tag) throws AuthException{
		String email = UserSession.getEmail(getThreadLocalRequest());
		User user = userRepository.requireProfile(email);

		return personalizationManager.getAdvertsUsingTag(tag, user.getUsername());
	}
}
