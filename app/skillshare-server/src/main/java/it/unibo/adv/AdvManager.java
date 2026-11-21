package it.unibo.adv;

import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import it.unibo.profile.AuthenticationInterface;
import it.unibo.profile.Utente;
import it.unibo.skill.Tag;
import it.unibo.skill.TagException;
import it.unibo.skill.TagRepository;

import java.util.Date;
import java.util.List;
import java.util.UUID;

/**Gestisce la pubblicazione degli annunci.
 * <p>
 *     Valida l'annuncio con {@link AdvValidator}; <br>
 *     crea nel catalogo i tag della controprestazione e salva l'annuncio tramite {@link AdvInterface}.
 * </p>
 */
public class AdvManager {
    private final AdvInterface adverts;         // Repository degli annunci
    private final AuthenticationInterface users;// Repository degli autori
    private final TagRepository tags;           // Catalogo dei tag: per la controprestazione

    /**Costruisce un {@code AdvManager}
     *
     * @param adverts repository degli <i>annunci</i>: non {@code null}
     * @param users repository degli <i>utenti</i>: non {@code null}
     * @param tags <i>catalogo</i> dei tag: non {@code null}
     */
    AdvManager(AdvInterface adverts, AuthenticationInterface users, TagRepository tags) {
        this.adverts = adverts;
        this.users = users;
        this.tags = tags;
    }

    /**Pubblica un annuncio relativo ad un autore
     * @param advert annuncio compilato dall'utente, non {@code null}
     * @param email email dell'utente autore
     * @return l'annuncio normalizzato e salvato, con i campi assegnati dal server
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non esiste
     * @throws AdvException con {@link AdvError#NO_PROFILE_TAGS} se il profilo non ha tag, <br>
     *  oppure con l'elenco di tutti gli errori riscontrati se l'annuncio non è conforme
     * @implNote Con la pubblicazione rifiutata non viene salvato né l'annuncio né alcun tag.
     */
    public Advert publish(Advert advert, String email) throws AuthException, AdvException {
        Utente author = users.requireProfile(email);    // verifica di esistenza dell'utente e autenticazione
        List<Tag> authorTags = author.getTag();
        if (authorTags == null || authorTags.isEmpty()) // verifica dei tag del profilo autore
            throw new AdvException(List.of(AdvError.NO_PROFILE_TAGS));

        List<AdvError> errors = AdvValidator.validate(advert, authorTags);
        if (!errors.isEmpty())                          // verifica di conformità dell'annuncio
            throw new AdvException(errors);
                                                        // Processo di normalizzazione e pubblicazione
        Advert compliantAdvert = AdvValidator.normalize(advert);
        addRequestedTags(compliantAdvert.getRequestedSkills());
        compliantAdvert.setId(UUID.randomUUID().toString());
        compliantAdvert.setAuthor(author.getUsername());
        compliantAdvert.setPublicationDate(new Date());

        adverts.saveAdvert(compliantAdvert);
        return compliantAdvert;
    }

    /**Restituisce gli annunci di un utente.
     * @param email email dell'utente autore
     * @return gli annunci dell'utente, ordinati dal più recente; <br> lista vuota se non ne ha pubblicati
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non esiste
     */
    public List<Advert> getUserAdverts(String email) throws AuthException {
        return adverts.getAdvertsByAuthor(users.requireProfile(email).getUsername());
    }

    /**Inserisce i tag della controprestazione nel catalogo dei tag.
     * @param requestedSkills i tag della controprestazione
     */
    private void addRequestedTags(List<Tag> requestedSkills) {
        for (Tag skill : requestedSkills) {
            try {
                tags.findOrCreate(skill.getName());
            } catch (TagException e) {
                throw new IllegalStateException("Tag già validato rifiutato dal catalogo: " + skill.getName(), e);
            }/* Sarebbe dovuto ad una incoerenza tra la componente di validazione chiamata da
                findOrCreate() e quella di AdvValidator.validate(advert, authorTags) in publish()   */
        }
    }

    public void  removeAdvert(String advertId) {
            Advert advert = adverts.searchAdvertById(advertId);
            System.out.println("TROVATO=" + advert);
            adverts.removeAdvert(advert);
    }
}
