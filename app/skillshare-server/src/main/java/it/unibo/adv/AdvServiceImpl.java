package it.unibo.adv;


import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;
import it.unibo.profile.AuthException;
import it.unibo.profile.UserAuthRepository;
import it.unibo.skill.TagRepository;

/**
 * Implementazione server del servizio di accesso agli annunci.
 * <p>
 *     Riceve le chiamate RPC dal client e delega la logica applicativa
 *     alle classi dedicate, mantenendo la servlet semplice e funzionale.
 * </p>
 */

public class AdvServiceImpl extends RemoteServiceServlet implements AdvService {
    private final AdvManager manager;

    /**Costruttore usato dal server.
     * <p>
     *     Crea l'{@link AdvManager} con i repository di annunci, utenti e tag
     * </p>
     */
    public AdvServiceImpl() {
       this.manager = new AdvManager(new AdvRepository(), new UserAuthRepository(), new TagRepository());
    }

    /**Costruttore usato nei test.
     * <p> Permette di iniettare un {@link AdvManager} mockato. </p>
     */
    AdvServiceImpl(AdvManager manager){
        this.manager=manager;
    }

    /**{@inheritDoc}
     * @implNote delega direttamente a {@link AdvManager#publish(Advert, String)} la logica di pubblicazione.
     */
    @Override
    public Advert publish(Advert advert, String mailUtente) throws AuthException, AdvException {
        return manager.publish(advert, mailUtente);
    }
}
