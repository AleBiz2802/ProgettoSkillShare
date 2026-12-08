package it.unibo.adv;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;
import it.unibo.database.DatabaseTransactionRunner;
import it.unibo.profile.AuthException;
import it.unibo.profile.UserRepository;
import it.unibo.profile.UserSession;
import it.unibo.skill.TagRepository;
import it.unibo.exchange.ExchangeRequestRepository;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementazione server del servizio di accesso agli annunci.
 * <p>
 * Riceve le chiamate RPC dal client e delega la logica applicativa
 * alle classi dedicate, mantenendo la servlet semplice e funzionale.
 * </p>
 */
public class AdvServiceImpl extends RemoteServiceServlet implements AdvService {
    private final AdvManager manager;

    /**
     * Costruttore usato dal server.
     * <p> Crea l'{@link AdvManager} con i repository di annunci, utenti e tag e con un {@link DatabaseTransactionRunner} </p>
     */
    public AdvServiceImpl() {
        this.manager = new AdvManager(new AdvRepository(), new UserRepository(), new TagRepository(), new ExchangeRequestRepository(), new DatabaseTransactionRunner(), Clock.systemDefaultZone());
    }

    /**
     * Costruttore usato nei test.
     * <p> Permette di iniettare un {@link AdvManager} mockato. </p>
     */
    AdvServiceImpl(AdvManager manager) {
        this.manager = manager;
    }

    /**{@inheritDoc}
     * @implNote legge l'email dell'utente con {@link UserSession#getEmail} e delega a {@link AdvManager#publish(Advert, String)} la logica di pubblicazione.
     */
    @Override
    public Advert publish(Advert adv) throws AuthException, AdvException {
        return manager.publish(adv, UserSession.getEmail(getThreadLocalRequest()));
    }

    /**{@inheritDoc}
     * @implNote legge l'email dell'utente con {@link UserSession#getEmail} e delega a {@link AdvManager#getUserAdverts(String)}.
     */
    @Override
    public List<Advert> getMyAdvs() throws AuthException {
        return new ArrayList<>(manager.getUserAdverts(UserSession.getEmail(getThreadLocalRequest())));
    }   // GWT-RPC serializza solo alcune liste concrete


    /**{@inheritDoc}
     * @implNote Recupera l'email dalla sessione e delega
     * a {@link AdvManager#getMyAdvert(String, String)}.
     */
    @Override
    public Advert getMyAdvert(String id) throws AuthException, AdvException {
        return manager.getMyAdvert(id, UserSession.getEmail(getThreadLocalRequest()));
    }

    /**{@inheritDoc}
     * @implNote Recupera l'email dalla sessione e delega a {@link AdvManager#modify(String, String, Advert)}.
     */
    @Override
    public Advert updateAdvert(String id, Advert advert) throws AuthException, AdvException {
        return manager.modify(id, UserSession.getEmail(getThreadLocalRequest()), advert);
    }

    /**{@inheritDoc}
     * @implNote Recupera l'email dalla sessione e delega a {@link AdvManager#previewModify(String, String, Advert)}.
     */
    @Override
    public AdvertUpdateEffects previewUpdate(String id, Advert advert) throws AuthException, AdvException {
        return manager.previewModify(id, UserSession.getEmail(getThreadLocalRequest()), advert);
    }

    /**{@inheritDoc}
     * @implNote Recupera l'email dalla sessione e delega a {@link AdvManager#removeAdvert(String, String)}.
     */
    @Override
    public void removeAdvert(String advId) throws AuthException, AdvException {
        this.manager.removeAdvert(advId, UserSession.getEmail(getThreadLocalRequest()));
    }

    /**{@inheritDoc}
     * @implNote Recupera l'email dalla sessione e delega a {@link AdvManager#getOtherUsersAdverts(String)}.
     */
    @Override
    public List<Advert> getOtherUsersAdverts() throws AuthException {
        return this.manager.getOtherUsersAdverts(UserSession.getEmail(getThreadLocalRequest()));
    }

    /**{@inheritDoc}
     * @implNote Recupera l'email dalla sessione e delega a {@link AdvManager#getOtherUsersAdvert(String, String)}.
     */
    @Override
    public Advert getOtherUsersAdvert(String id) throws AuthException, AdvException {
        return this.manager.getOtherUsersAdvert(id, UserSession.getEmail(getThreadLocalRequest()));
    }

    /**{@inheritDoc} */
    @Override
    public List<Advert> retrieveAuthorsAdverts(String author){
        return this.manager.retrieveAuthorsAdverts(author);
    }
}
