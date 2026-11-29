package it.unibo.skill;

import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;
import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;

import java.util.List;

/**Servizio che espone al client il catalogo dei tag di competenza. */
@RemoteServiceRelativePath("tag")
public interface TagService extends RemoteService {
    /**Suggerisce i tag del catalogo che iniziano con il testo scritto.
     * @param text prefisso anche integrale del/i tag da suggerire
     * @param excludedTags tag già presenti nella sezione (che non verranno suggeriti)
     * @return al massimo 9 tag del catalogo, come restituiti da {@code TagRepository.suggest}
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se non è presente un utente autenticato.
     */
    List<Tag> suggest(String text, List<Tag> excludedTags) throws AuthException;
    /**
     * Restituisce tutti i tag presenti nel catalogo delle competenze.
     *
     * @return lista completa dei tag
     * @throws AuthException se l'utente non è autenticato
     */
    List<Tag> listTags() throws AuthException;
}
