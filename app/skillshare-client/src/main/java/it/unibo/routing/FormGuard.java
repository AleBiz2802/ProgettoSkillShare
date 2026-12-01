package it.unibo.routing;

import com.google.gwt.user.client.Window;
import it.unibo.App;
import it.unibo.HasChanges;

/**
 * Protegge le modifiche non salvate del modulo aperto.
 * <p>
 * Conosce un solo modulo alla volta, quello registrato con {@link #register(HasChanges)}: prima di lasciare la pagina,
 * chiudere il riquadro del modulo o chiudere la finestra chiede conferma se il modulo ha modifiche non salvate.
 * </p>
 * @see App
 */
public final class FormGuard {
    private static final String MESSAGE = "Ci sono modifiche non salvate. Vuoi uscire senza salvarle?";
    private static HasChanges guardedForm;

    public FormGuard() {
    }

    /** Registra il modulo attualmente aperto. */
    public static void register(HasChanges form) {
        guardedForm = form;
    }

    /** Rimuove il modulo registrato. */
    public static void unregister() {
        guardedForm = null;
    }

    /**
     * Chiede conferma dell'abbandono se il modulo registrato ha modifiche non salvate.
     * @return {@code true} se si può proseguire (quando non ci sono modifiche o l'utente ha confermato l'abbandono);
     * <br> {@code false} se l'utente ha annullato
     */
    public static boolean confirmLeave() {
        return guardedForm == null || !guardedForm.hasPendingChanges() || Window.confirm(MESSAGE);
    }

    /** Lascia il modulo: lo avvisa dell'abbandono e lo rimuove. */
    public static void leave() {
        if (guardedForm != null) {
            guardedForm.onLeave();
        }
        unregister();
    }

    /**
     * Chiude il modulo registrato senza lasciare la pagina
     * <p> Chiede l'abbandono e, se l'utente conferma o non ci sono modifiche, lo lascia.</p>
     * @return {@code false} se l'utente ha rifiutato di abbandonare il modulo, che resta aperto con i valori inseriti
     */
    public static boolean dismiss() {
        if (!confirmLeave()) {
            return false;
        }
        leave();
        return true;
    }

    /**
     * Chiede conferma alla chiusura o al ricaricamento della finestra se il modulo registrato ha modifiche non
     * salvate.
     */
    public static void installClosingHandler() {
        Window.addWindowClosingHandler(event -> {
            if (guardedForm != null && guardedForm.hasPendingChanges()) {
                event.setMessage(MESSAGE);
            }
        });
    }
}
