package it.unibo.adv;

import it.unibo.database.TransactionRunner;
import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import it.unibo.profile.AuthenticationInterface;
import it.unibo.profile.User;
import it.unibo.skill.Tag;
import it.unibo.skill.TagException;
import it.unibo.skill.TagRepository;
import it.unibo.skill.TagValidator;
import it.unibo.exchange.ExchangeRequestRepository;
import it.unibo.exchange.ExchangeRequest;
import it.unibo.exchange.ExchangeRequestManager;
import it.unibo.exchange.ExchangeRequestStatus;
import it.unibo.exchange.ExchangeRequestUpdate;
import it.unibo.exchange.UpdateReason;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Gestisce la pubblicazione degli annunci.
 * <p>
 * Valida l'annuncio con {@link AdvValidator}; <br> crea nel catalogo i tag della controprestazione e salva l'annuncio
 * tramite {@link AdvInterface}.
 * </p>
 */
public class AdvManager {
    private final AdvInterface adverts;         // Repository degli annunci
    private final AuthenticationInterface users;// Repository degli autori
    private final TagRepository tags;           // Catalogo dei tag: per la controprestazione
    private final TransactionRunner transactions;
    private final ExchangeRequestRepository exchangeRequests;
    private final Clock clock;                  // Orologio per l'istante degli aggiornamenti delle richieste

    /**
     * Costruisce un {@code AdvManager}
     * @param adverts          repository degli <i>annunci</i>: non {@code null}
     * @param users            repository degli <i>utenti</i>: non {@code null}
     * @param tags             <i>catalogo</i> dei tag: non {@code null}
     * @param exchangeRequests repository delle <i>richieste</i> di scambio: non {@code null}
     * @param transactions     esecutore delle <i>transazioni</i>: non {@code null}
     * @param clock            <i>orologio</i> per l'istante degli aggiornamenti delle richieste: non {@code null}
     */
    AdvManager(AdvInterface adverts, AuthenticationInterface users, TagRepository tags, ExchangeRequestRepository exchangeRequests, TransactionRunner transactions, Clock clock) {
        this.adverts = adverts;
        this.users = users;
        this.tags = tags;
        this.exchangeRequests = exchangeRequests;
        this.transactions = transactions;
        this.clock = clock;
    }

    /**
     * Inserisce i tag della controprestazione nel catalogo dei tag.
     * @param requestedSkills i tag della controprestazione
     */
    private void addRequestedTags(List<Tag> requestedSkills) {
        for (Tag skill : requestedSkills) {
            try {
                tags.findOrCreate(skill.getName());
            } catch (TagException e) {
                throw new IllegalStateException("Tag già validato rifiutato dal catalogo: " + skill.getName(), e);
            }/* Sarebbe dovuto ad una incoerenza tra la componente di validazione chiamata da
                findOrCreate() e quella di AdvValidator.validate(advert, authorTags) in validateAndNormalize()   */
        }
    }

    /**
     * Verifica che il profilo dell'autore abbia dei tag, valida l'annuncio e ne restituisce la copia normalizzata.
     * @param advert annuncio compilato dall'utente
     * @param author profilo dell'autore
     * @return la copia normalizzata dell'annuncio, senza i campi assegnati dal server
     * @throws AdvException con {@link AdvError#NO_PROFILE_TAGS} se il profilo non ha tag, <br> con
     *                      {@link AdvError#INVALID_ADVERT} se l'annuncio è {@code null}, <br> oppure con l'elenco di
     *                      tutti gli errori riscontrati se l'annuncio non è conforme
     */
    private Advert validateAndNormalize(Advert advert, User author) throws AdvException {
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

        return AdvValidator.normalize(advert);
    }

    /**
     * Crea nel catalogo i tag della controprestazione e salva l'annuncio.
     * @param advert annuncio già validato e normalizzato
     * @return l'annuncio salvato
     * @implSpec Va chiamato dentro una <b>transazione</b>: i due salvataggi vanno confermati o annullati insieme.
     */
    private Advert persist(Advert advert) {
        addRequestedTags(advert.getRequestedSkills());
        adverts.saveAdvert(advert);
        return advert;
    }

    /**
     * Rimuove un annuncio dell'utente autenticato.
     * @param advertId l'id dell'annuncio da rimuovere
     * @param email    email dell'utente autenticato
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non esiste
     * @throws AdvException  con {@link AdvError#ADVERT_NOT_AVAILABLE} se l'annuncio non esiste o non appartiene
     *                       all'utente
     * @implNote Verifica del proprietario e rimozione avvengono nella stessa <b>transazione</b>: se fallisce l'annuncio
     * non viene rimosso.
     */
    public void removeAdvert(String advertId, String email) throws AuthException, AdvException {
        transactions.<Void,AuthException,AdvException>call(() -> {
            User author = users.requireProfile(email);
            adverts.removeAdvert(getOwnedAdvert(advertId, author));
            return null;
        });
    }

    /**
     * Pubblica un annuncio relativo ad un autore
     * @param advert annuncio compilato dall'utente, non {@code null}
     * @param email  email dell'utente autore
     * @return l'annuncio normalizzato e salvato, con i campi assegnati dal server
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non esiste
     * @throws AdvException  con {@link AdvError#NO_PROFILE_TAGS} se il profilo non ha tag, <br> oppure con l'elenco di
     *                       tutti gli errori riscontrati se l'annuncio non è conforme
     * @implNote Lettura del profilo, validazione e salvataggio avvengono nella stessa transazione <br> Con la
     * pubblicazione rifiutata non viene salvato né l'annuncio né alcun tag.
     */
    public Advert publish(Advert advert, String email) throws AuthException, AdvException {
        return transactions.<Advert,AuthException,AdvException>call(() -> {
            User author = users.requireProfile(email);
            Advert compliantAdvert = validateAndNormalize(advert, author);

            compliantAdvert.setId(UUID.randomUUID().toString());
            compliantAdvert.setAuthor(author.getUsername());
            compliantAdvert.setPublicationDate(new Date());
            compliantAdvert.setStatus(AdvertStatus.PUBLISHED);

            return persist(compliantAdvert);
        });
    }

    /**
     * Restituisce gli annunci di un utente.
     * @param email email dell'utente autore
     * @return gli annunci dell'utente, ordinati dal più recente; <br> lista vuota se non ne ha pubblicati
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non esiste
     */
    public List<Advert> getUserAdverts(String email) throws AuthException {
        return adverts.getAdvertsByAuthor(users.requireProfile(email).getUsername());
    }

    /**
     * Verifica che il proprietario dell'annuncio da modificare e la utente che sta cercando di fare la modifica siano
     * coerenti
     * @param id l'id dell'annuncio
     * @return l'annuncio da modificare
     * @throws AdvException con  {@link AdvError#ADVERT_NOT_AVAILABLE}
     * @implNote la email dell'utente viene preso dalla sessione in {@link AdvServiceImpl} e passata aquesto metodo
     */
    private Advert getOwnedAdvert(String id, User user) throws AdvException {
        Advert advert = adverts.searchAdvertById(id);
        String username = user.getUsername();

        if (advert == null || !username.equals(advert.getAuthor())) {
            throw new AdvException(List.of(AdvError.ADVERT_NOT_AVAILABLE));
        }
        return advert;
    }

    /**
     * Recupera un annuncio appartenente all'utente autenticato.
     * @param id    identificativo dell'annuncio
     * @param email email dell'utente autenticato
     * @return annuncio richiesto
     * @throws AuthException se l'utente non è autenticato
     * @throws AdvException  se l'annuncio non esiste o non appartiene all'utente
     */
    public Advert getMyAdvert(String id, String email) throws AuthException, AdvException {
        return getOwnedAdvert(id, users.requireProfile(email));
    }

    /**
     * Modifica un anuncio normalizzando tutti i campi e poi riaggiustando i campi che prevengono dal server.
     * @param id            l'id dell'annuncio da modificare
     * @param email         la mail dell'utente per verificare la proprieta' dell'annuncio e prendere le sue tag
     * @param updatedAdvert Advert con i campi modificati creati dall'utente
     * @return l'annuncio da modificare
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED}
     * @throws AdvException  con {@link AdvError#ADVERT_NOT_AVAILABLE} o errori realtivi ai campi dell'advert
     * @implNote l'email viene recuperata dalla sessione <br> Lettura del profilo e dell'annuncio, validazione e
     * salvataggio avvengono nella stessa <b>transazione</b>. <br> Nella stessa transazione, ogni richiesta
     * {@link ExchangeRequestStatus#WAITING} o {@link ExchangeRequestStatus#INVALIDATED} dell'annuncio registra
     * l'effetto della modifica e ricalcola le competenze offerte.
     */
    public Advert modify(String id, String email, Advert updatedAdvert) throws AdvException, AuthException {
        return transactions.<Advert,AuthException,AdvException>call(() -> {
            User author = users.requireProfile(email);
            Advert original = getOwnedAdvert(id, author);
            Advert modifiedAdvert = validateAndNormalize(updatedAdvert, author);

            modifiedAdvert.setId(original.getId());
            modifiedAdvert.setAuthor(original.getAuthor());
            modifiedAdvert.setPublicationDate(original.getPublicationDate());
            modifiedAdvert.setStatus(AdvertStatus.PUBLISHED);

            Advert saved = persist(modifiedAdvert);

            // Applica la modifica alle richieste in attesa o invalidate dell'annuncio
            Date at = new Date(clock.millis());
            for (ExchangeRequest request : exchangeRequests.findRequestsByAdvertId(original.getId())) {
                ExchangeRequestStatus status = request.getStatus();
                if (status == null || !status.isEditable()) {
                    continue;
                }
                User student = users.findByUsername(request.getStudentUsername());
                boolean cancelled = ExchangeRequestManager.refreshOfferedSkills(request, student.getTag(), saved.getRequestedSkills(), at);

                UpdateReason reason = cancelled ? null : effectOn(request, saved);
                if (reason != null) {
                    request.record(new ExchangeRequestUpdate(at, reason));
                }
                exchangeRequests.updateRequest(request);
            }
            return saved;
        });
    }

    /**
     * Determina l'invalidazione dovuta alla modifica dell'annuncio, senza modificare la richiesta.
     * @param request  la richiesta, con le competenze offerte già ricalcolate
     * @param modified l'annuncio dopo la modifica
     * @return il motivo dell'aggiornamento da registrare
     */
    private UpdateReason effectOn(ExchangeRequest request, Advert modified) {
        if (request.getStatus() != ExchangeRequestStatus.WAITING) {
            return null;
        }
        if (!modified.getAvailability().contains(request.getTimeSlot())) {
            return UpdateReason.SLOT_REMOVED;
        }
        for (Tag interest : request.getInterestedSkills()) {
            if (TagValidator.findEquivalent(modified.getTaughtSkills(), interest.getName()) == null) {
                return UpdateReason.INTEREST_SKILL_REMOVED;
            }
        }
        return null;
    }

    /**
     * Restituisce tutti gli annunci sul database a meno di quelli dell'utente autenticato
     * @param email email dell'utente autenticato
     * @return lista di annunci
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non esiste
     */
    public List<Advert> getOtherUsersAdverts(String email) throws AuthException {
        String username = users.requireProfile(email).getUsername();
        ArrayList<Advert> advs = new ArrayList<>(adverts.retrieveAdverts());
        advs.removeIf(advert -> Objects.equals(username, advert.getAuthor()));
        return advs;
    }

    /**
     * Recupera un annuncio pubblicato da un altro utente.
     * @param id    identificativo dell'annuncio
     * @param email email dell'utente autenticato
     * @return l'annuncio richiesto
     * @throws AuthException con {@link AuthError#NOT_AUTHENTICATED} se l'email è {@code null} o l'utente non esiste
     * @throws AdvException  con {@link AdvError#ADVERT_NOT_AVAILABLE} se l'annuncio non esiste o è dell'utente stesso
     */
    public Advert getOtherUsersAdvert(String id, String email) throws AuthException, AdvException {
        String username = users.requireProfile(email).getUsername();
        Advert advert = adverts.searchAdvertById(id);
        if (advert == null || Objects.equals(username, advert.getAuthor())) {
            throw new AdvException(List.of(AdvError.ADVERT_NOT_AVAILABLE));
        }
        return advert;
    }

    /**
     * Recupera la lista degli annunci sul database solo dell'autore definito
     * @param username dell'autore degli annunci da mostrare
     */
    public List<Advert> retrieveAuthorsAdverts(String username) {
        return adverts.getAdvertsByAuthor(username);
    }
}
