package it.unibo.adv;

import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import it.unibo.profile.StoredUser;
import it.unibo.profile.UserAuthRepository;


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
 * Valida i dati e crea un nuovo annuncio per l'utente indicato.
 * <p>
 * L'email viene normalizzata prima di verificare che l'utente sia registrato.
 * Tutti i campi testuali devono essere non nulli e non vuoti, e il costo
 * della prestazione deve essere strettamente positivo. Un utente non può
 * avere due annunci con lo stesso titolo.
 *
 * @param titolo            titolo dell'annuncio
 * @param descrizione       descrizione dell'annuncio
 * @param dispOraria        disponibilità oraria dell'utente
 * @param competenza        competenza a cui si riferisce l'annuncio
 * @param mailUtente        email dell'utente autore dell'annuncio
 * @param costoPrestazione  costo della prestazione, deve essere maggiore di zero
 * @return l'annuncio creato e salvato sul database
 * @throws AuthException            se l'email è nulla o l'utente non è registrato
 *                                  ({@link AuthError#INVALID_CREDENTIALS})
 * @throws IllegalArgumentException se un campo è nullo o vuoto, se il costo non è
 *                                  positivo, o se l'utente ha già un annuncio con
 *                                lo stesso titolo
 */
    public Advert addOnDb(
            String titolo,
            String descrizione,
            String dispOraria,
            String competenza,
            String mailUtente,
            float costoPrestazione) throws AuthException {
        StoredUser user = users.trovaPerEmail(mailUtente);
        if (user == null) throw new AuthException(AuthError.INVALID_CREDENTIALS);
        String email = user.getProfile().getEmail();
        if (titolo == null || titolo.isBlank())
            throw new IllegalArgumentException("Titolo mancante");
        if (descrizione == null || descrizione.isBlank())
            throw new IllegalArgumentException("Descrizione mancante");
        if (dispOraria == null || dispOraria.isBlank())
            throw new IllegalArgumentException("Disponibilità oraria mancante");
        if (competenza == null || competenza.isBlank())
            throw new IllegalArgumentException("Competenza mancante");
        if (costoPrestazione <= 0)
            throw new IllegalArgumentException("Prezzo non valido");

        Advert advert = new Advert();
        advert.setTitolo(titolo);
        advert.setDescrizione(descrizione);
        advert.setDispOraria(dispOraria);
        advert.setCompetenza(competenza);
        advert.setMailUtente(email);
        advert.setCostoPrestazione(costoPrestazione);

        if (!executor.saveOnDb(advert)) {
            throw new IllegalArgumentException("L'annuncio esiste già");
        }
        return advert;
    }
}
