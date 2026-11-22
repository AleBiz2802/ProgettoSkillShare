package it.unibo.profile;

import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;

import it.unibo.skill.Tag;
import it.unibo.skill.TagException;

import java.util.List;

@RemoteServiceRelativePath("profile")
public interface PersonalizationService extends RemoteService {
    /**
     * Aggiorna la biografia e i tag del profilo dell'utente autenticato.
     *
     * @param bio  nuova biografia
     * @param tags nuovi tag del profilo
     * @return il profilo aggiornato
     * @throws AuthException               se l'utente non è autenticato
     * @throws ProfileException            se i dati del profilo non sono validi
     * @throws it.unibo.skill.TagException se uno dei tag non è valido
     */
    Utente updateProfile(String bio, List<Tag> tags) throws AuthException, ProfileException, it.unibo.skill.TagException;

    /**
     * Rimuove la foto profilo dell'utente autenticato.
     *
     * @return il profilo aggiornato senza foto
     * @throws AuthException    se l'utente non è autenticato
     * @throws ProfileException se si verifica un errore del profilo
     * @throws TagException     se si verifica un errore relativo ai tag
     */
    Utente removePhoto() throws AuthException, ProfileException, TagException;

     /**
     * Fa vedere tutte le advert dell'utente che include il tag definito.
     * @param tag  il tag da cercare
     * @return La lista dell'advert dell'utente che contiene la tag
     * @throws AuthException se l'utente non è autenticato
     */
    List<String> getAdvertsUsingTag(Tag tag) throws AuthException;


}
