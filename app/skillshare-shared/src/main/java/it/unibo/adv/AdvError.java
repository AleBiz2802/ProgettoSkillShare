package it.unibo.adv;

import it.unibo.error.ErrorWithMessage;

import static it.unibo.adv.AdvValidator.MIN_SLOT_MINUTES;
import static it.unibo.adv.AdvValidator.SLOT_STEP_MINUTES;

/**Motivi per cui un annuncio non è conforme e il server rifiuta la pubblicazione.
 *
 * <p>Ogni valore porta il messaggio da mostrare all'utente</p>
 */
public enum AdvError implements ErrorWithMessage {
    TITLE_MISSING("Il titolo è obbligatorio"),
    TAUGHT_SKILLS_MISSING("Indica almeno una competenza insegnata"),
    SKILL_NOT_IN_PROFILE("Competenza non presente nel profilo"),
    REQUESTED_SKILLS_MISSING("Indica le competenze richieste per la controprestazione"),
    INVALID_REQUESTED_SKILL("Competenza richiesta non valida"),
    AVAILABILITY_MISSING("Indica almeno una fascia di disponibilità oraria"),
    TIME_SLOT_TOO_SHORT("Ogni fascia oraria deve durare almeno " + MIN_SLOT_MINUTES + " minuti"),
    INVALID_TIME_SLOT("Fascia oraria non supportata: inizio e fine devono essere nella stessa giornata, "
            + "a passi di " + SLOT_STEP_MINUTES + " minuti, con l'inizio prima della fine"),
    TIME_SLOT_DUPLICATE("Fascia oraria già impostata"),
    NO_PROFILE_TAGS("Non puoi creare un annuncio senza tag di competenza nel profilo"),
    ADVERT_NOT_AVAILABLE("Annuncio non disponibile"),
    INVALID_ADVERT("Dati dell'annuncio mancanti o non validi"),
    EXCHANGE_IN_PROGRESS("L'annuncio ha uno scambio in corso: potrai rimuoverlo dopo la sua conclusione");

    private final String message;

    AdvError(String message) {
        this.message = message;
    }

    /** Restituisce il messaggio associato all'errore
     * @return il messaggio da mostrare all'utente
     */
    @Override
    public String getMessage() {
        return message;
    }
}
