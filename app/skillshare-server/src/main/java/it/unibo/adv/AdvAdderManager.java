package it.unibo.adv;

import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import it.unibo.profile.StoredUser;
import it.unibo.profile.UserAuthRepository;
import it.unibo.profile.Utente;
import it.unibo.skill.Tag;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.UUID;


/**
 * Gestisce la creazione di nuovi annunci da parte degli utenti registrati.
 * <p>
 * Si occupa della validazione dei dati ricevuti e della verifica dell'utente,
 * delegando il salvataggio effettivo a {@link AdvAdderExecutor}.
 */
public class AdvAdderManager {
    /** Executor utilizzato per salvare gli annunci sul database. */
    private final AdvAdderExecutor executor;
    /** Repository utilizzato per verificare l'esistenza degli utenti e normalizzare le email. */
    private final UserAuthRepository users = new UserAuthRepository();

    /**
     * Crea un manager che salva gli annunci tramite l'executor indicato.
     *
     * @param executor executor usato per la persistenza degli annunci
     */
    AdvAdderManager(AdvAdderExecutor executor) {
        this.executor = executor;
    }
/**
 * Valida l'annuncio e lo salva per l'utente indicato.
 * <p>
 * L'annuncio viene normalizzato e validato con {@link AdvValidator}, usando i tag del profilo
 * dell'autore. Se è conforme, il server compila identificativo, autore (lo username del profilo)
 * e data di pubblicazione, e lo salva. La descrizione è facoltativa e lo stesso titolo
 * può essere usato da più annunci.
 *
 * @param advert            annuncio compilato dall'utente
 * @param mailUtente        email dell'utente autore dell'annuncio
 * @return l'annuncio creato e salvato sul database
 * @throws AuthException se l'email è nulla o l'utente non è registrato
 *                       ({@link AuthError#INVALID_CREDENTIALS})
 * @throws AdvException  se il profilo non ha tag ({@link AdvError#NO_PROFILE_TAGS})
 *                       o se l'annuncio non è conforme, con tutti gli errori riscontrati
 */
    public Advert addOnDb(Advert advert, String mailUtente) throws AuthException, AdvException {
        StoredUser user = users.trovaPerEmail(mailUtente);
        if (user == null) throw new AuthException(AuthError.INVALID_CREDENTIALS);
        Utente profile = user.getProfile();

        List<Tag> authorTags = profile.getTag();
        if (authorTags == null || authorTags.isEmpty())
            throw new AdvException(Collections.singletonList(AdvError.NO_PROFILE_TAGS));

        Advert normalized = AdvValidator.normalize(advert);
        List<AdvError> errors = AdvValidator.validate(normalized, authorTags);
        if (!errors.isEmpty()) throw new AdvException(errors);

        normalized.setId(UUID.randomUUID().toString());
        normalized.setAuthor(profile.getUsername());
        normalized.setPublicationDate(new Date());

        executor.saveOnDb(profile.getEmail(), normalized);
        return normalized;
    }
}
