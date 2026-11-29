package it.unibo.skill;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;
import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import it.unibo.profile.UserSession;

import java.util.ArrayList;
import java.util.List;

/**Implementazione server del servizio di gestione tag.
 * <p>
 *     Verifica l'utente autenticato e delega la logica al {@link TagRepository}.
 * </p>
 */
public class TagServiceImpl extends RemoteServiceServlet implements TagService {
    private final TagRepository tagRepository;

    public TagServiceImpl() {
        this.tagRepository = new TagRepository();
    }
    /**Costruttore usato nei test.*/
    TagServiceImpl(TagRepository tagRepository) {
        this.tagRepository = tagRepository;
    }

    /**{@inheritDoc}
     * @implNote delega a {@link TagRepository#suggest(String, List)}
     */
    public List<Tag> suggest(String text, List<Tag> excludedTags) throws AuthException {
        if (UserSession.getEmail(getThreadLocalRequest()) == null)
            throw new AuthException(AuthError.NOT_AUTHENTICATED);

        return new ArrayList<>(tagRepository.suggest(text, excludedTags));
    }   // GWT-RPC serializza solo alcune liste concrete

    /**
     * Restituisce tutti i tag del catalogo all'utente autenticato.
     * @implNote GWT-RPC richiede una lista concreta serializzabile.
     */
    @Override
    public List<Tag> listTags() throws AuthException {
        if (UserSession.getEmail(getThreadLocalRequest()) == null) {
            throw new AuthException(AuthError.NOT_AUTHENTICATED);
        }

        return new ArrayList<>(tagRepository.listTags());
    }
}
