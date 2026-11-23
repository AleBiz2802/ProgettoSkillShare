package it.unibo.adv;

import it.unibo.DatabaseCore;
import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import it.unibo.profile.AuthenticationInterface;
import it.unibo.profile.User;
import it.unibo.skill.Tag;
import it.unibo.skill.TagException;
import it.unibo.skill.TagRepository;

import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * Gestisce la pubblicazione degli annunci.
 * <p>
 * Valida l'annuncio con {@link AdvValidator}; <br>
 * crea nel catalogo i tag della controprestazione e salva l'annuncio tramite {@link AdvInterface}.
 * </p>
 */
public class AdvManager {
    private final AdvInterface adverts;         // Repository degli annunci
    private final AuthenticationInterface users;// Repository degli autori
    private final TagRepository tags;           // Catalogo dei tag: per la controprestazione

    private void addRequestedTagsWithoutCommit(List<Tag> requestedSkills) {
        for (Tag skill : requestedSkills) {
            try {
                tags.findOrCreateWithoutCommit(skill.getName());
            } catch (TagException e) {
                throw new IllegalStateException("Tag già validato rifiutato dal catalogo: " + skill.getName(), e);
            }
        }
    }

    /**
     * Costruisce un {@code AdvManager}
     *
     * @param adverts repository degli <i>annunci</i>: non {@code null}
     * @param users   repository degli <i>utenti</i>: non {@code null}
     * @param tags    <i>catalogo</i> dei tag: non {@code null}
     */
    AdvManager(AdvInterface adverts, AuthenticationInterface users, TagRepository tags) {
        this.adverts = adverts;
        this.users = users;
        this.tags = tags;
    }

    /**
     * Pubblica un annuncio relativo ad un autore
     *
     * @param advert annuncio compilato dall'utente, non {@code null}
     * @param email  email dell'utente autore
     * @return l'annuncio normalizzato e salvato, con i campi assegnati dal server
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non esiste
     * @throws AdvException  con {@link AdvError#NO_PROFILE_TAGS} se il profilo non ha tag, <br>
     *                       oppure con l'elenco di tutti gli errori riscontrati se l'annuncio non è conforme
     * @implNote Con la pubblicazione rifiutata non viene salvato né l'annuncio né alcun tag.
     */

    public Advert publish(Advert advert, String email) throws AuthException, AdvException {

        return DatabaseCore.<Advert, AuthException, AdvException>callInTransaction(() -> {
            User author = users.requireProfile(email);

            List<Tag> authorTags = author.getTag();
            if (authorTags == null || authorTags.isEmpty()) {
                throw new AdvException(List.of(AdvError.NO_PROFILE_TAGS));
            }

            if (advert == null) {
                throw new AdvException(List.of(AdvError.INVALID_ADVERT));
            }

            List<AdvError> errors = AdvValidator.validate(advert, authorTags);
            if (!errors.isEmpty()) {
                throw new AdvException(errors);
            }

            Advert compliantAdvert = AdvValidator.normalize(advert);
            compliantAdvert.setId(UUID.randomUUID().toString());
            compliantAdvert.setAuthor(author.getUsername());
            compliantAdvert.setPublicationDate(new Date());

            addRequestedTagsWithoutCommit(compliantAdvert.getRequestedSkills());
            adverts.saveAdvertWithoutCommit(compliantAdvert);

            return compliantAdvert;
        });
    }


    /**
     * Restituisce gli annunci di un utente.
     *
     * @param email email dell'utente autore
     * @return gli annunci dell'utente, ordinati dal più recente; <br> lista vuota se non ne ha pubblicati
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non esiste
     */
    public List<Advert> getUserAdverts(String email) throws AuthException {
        return adverts.getAdvertsByAuthor(users.requireProfile(email).getUsername());
    }

    /**
     * Inserisce i tag della controprestazione nel catalogo dei tag.
     *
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
            adverts.removeAdvert(advert);
    }

    /**
     * Verifica che il proprietario dell'annuncio da modificare e la utente che sta cercando di fare la modifica siano coerenti
     *
     * @param id    l'id dell'annuncio
     * @param email la mail dell'utente per ritirare la username
     * @return l'annuncio da modificare
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED}
     * @throws AdvException  con  {@link AdvError#ADVERT_NOT_AVAILABLE}
     * @implNote la email dell'utente viene preso dalla sessione in AdvserviceImpl e passata aquesto metodo
     */
    private Advert getOwnedAdvert(String id, User user) throws AdvException, AuthException {

        Advert advert = adverts.searchAdvertById(id);

        String username = user.getUsername();
        if (advert == null || !username.equals(advert.getAuthor())) {
            throw new AdvException(List.of(AdvError.ADVERT_NOT_AVAILABLE));
        }
        return advert;

    }

    /**
     * Recupera un annuncio appartenente all'utente autenticato.
     *
     * @param id    identificativo dell'annuncio
     * @param email email dell'utente autenticato
     * @return annuncio richiesto
     * @throws AuthException se l'utente non è autenticato
     * @throws AdvException  se l'annuncio non esiste o non appartiene all'utente
     */
    public Advert getMyAdvert(String id, String email) throws AuthException, AdvException {

        User user = users.requireProfile(email);
        return getOwnedAdvert(id, user);
    }


    /**
     * Modifica un anuncio normalizzando tutti i campi e poi riaggiustando i campi che prevengono dal server.
     *
     * @param id            l'id dell'annuncio da modificare
     * @param email         la mail dell'utente per verificare la proprieta' dell'annuncio e prendere le sue tag
     * @param updatedAdvert Advert con i campi modificati creati dall'utente
     * @return l'annuncio da modificare
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED}
     * @throws AdvException  con {@link AdvError#ADVERT_NOT_AVAILABLE} o errori realtivi ai campi dell'advert
     * @implNote l'email viene recuperata dalla sessione
     */

    public Advert modify(String id, String email, Advert updatedAdvert) throws AdvException, AuthException {

        return DatabaseCore.<Advert, AuthException, AdvException>callInTransaction(() -> {
            User author = users.requireProfile(email);

            Advert original = getOwnedAdvert(id, author);

            if (updatedAdvert == null) {
                throw new AdvException(List.of(AdvError.INVALID_ADVERT));
            }

            List<Tag> authorTags = author.getTag();
            if (authorTags == null || authorTags.isEmpty()) {
                throw new AdvException(List.of(AdvError.NO_PROFILE_TAGS));
            }

            List<AdvError> errors = AdvValidator.validate(updatedAdvert, authorTags);
            if (!errors.isEmpty()) {
                throw new AdvException(errors);
            }

            Advert modifiedAdvert = AdvValidator.normalize(updatedAdvert);

            modifiedAdvert.setId(original.getId());
            modifiedAdvert.setAuthor(original.getAuthor());
            modifiedAdvert.setPublicationDate(original.getPublicationDate());

            addRequestedTagsWithoutCommit(modifiedAdvert.getRequestedSkills());
            adverts.saveAdvertWithoutCommit(modifiedAdvert);

            return modifiedAdvert;
        });
    }

}
