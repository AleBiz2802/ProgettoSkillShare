package it.unibo;

import com.google.gwt.core.client.EntryPoint;
import com.google.gwt.dom.client.StyleInjector;

import it.unibo.layout.AppShell;
import it.unibo.routing.FormGuard;
import it.unibo.routing.PageHost;
import it.unibo.routing.Route;
import it.unibo.routing.Router;

import java.util.function.Consumer;

/**
 * Punto d'ingresso dell'applicazione e facciata delle sue funzioni di base, che inoltra a quattro componenti:
 * <ul>
 *     <li>{@link FormGuard}: le modifiche non salvate del modulo aperto;</li>
 *     <li>{@link Session}: l'uscita dall'account e la sessione scaduta;</li>
 *     <li>{@link Router}: la pagina corrente, la cronologia e il numero di navigazione;</li>
 *     <li>{@link PageHost}: la visualizzazione delle pagine nel documento.</li>
 * </ul>
 */
public class App implements EntryPoint {

    /**
     * Restituisce l'identificativo della navigazione corrente.
     * <p> Permette alle pagine di ignorare risposte RPC obsolete. </p>
     * @see AppCallback
     */
    public static int getNavigationRequest() {
        return Router.getNavigationRequest();
    }

    /** Registra il modulo attualmente aperto. */
    public static void registerForm(HasChanges form) {
        FormGuard.register(form);
    }

    /** Rimuove il modulo registrato. */
    public static void unregisterForm() {
        FormGuard.unregister();
    }

    /** Naviga verso una pagina senza parametri. */
    public static boolean navigate(Route page) {
        return Router.navigate(page.token(), null);
    }

    /**
     * Naviga verso una pagina senza parametri e, una volta mostrata, esegue un'azione sulla cornice.
     * @param afterShow azione da eseguire sulla cornice dopo aver mostrato la pagina;
     * @return {@code false} se l'utente ha rifiutato di abbandonare un modulo con modifiche non salvate
     * @implNote L'azione vale solo per questa navigazione: <br> se la pagina è già quella <i>corrente</i>, se l'utente
     * <i>annulla</i> la conferma di abbandono o se la pagina non si mostra, viene scartata;
     */
    public static boolean navigate(Route page, Consumer<AppShell> afterShow) {
        return Router.navigate(page.token(), afterShow);
    }

    /** Naviga verso una pagina con parametro */
    public static boolean navigate(Route page, String parameter) {
        return Router.navigate(page.token(parameter), null);
    }

    /**
     * Aggiorna il parametro della pagina corrente senza ricaricarla.
     */
    public static void replaceCurrentParameter(Route page, String parameter) {
        Router.replaceCurrentToken(page.token(parameter));
    }

    /**
     * Mostra di nuovo la pagina corrente, con i dati e l'utente aggiornati dal server.
     * @see #navigate(Route, Consumer)
     */
    public static void refresh() {
        Router.refresh();
    }

    /**
     * Chiude un modulo che sta in un riquadro, senza lasciare la pagina.
     * <p>
     * Se il modulo registrato ha modifiche non salvate chiede conferma dell'abbandono; se l'utente conferma, o non ci
     * sono modifiche, avvisa il modulo e lo rimuove.
     * </p>
     * @return {@code false} se l'utente ha rifiutato di abbandonare il modulo, che resta aperto con i valori inseriti
     */
    public static boolean dismissForm() {
        return FormGuard.dismiss();
    }

    /**
     * Torna alla pagina da cui si è arrivati; se non c'è, naviga verso {@code fallback}.
     * @param fallback pagina da aprire quando non c'è una pagina precedente riservata agli utenti autenticati
     * @return {@code false} se l'utente ha rifiutato di abbandonare un modulo con modifiche non salvate
     * @see #navigateBack(Consumer)
     */
    public static boolean navigateBack(Route fallback) {
        return Router.navigateBack(fallback, null);
    }

    /**
     * Torna alla pagina da cui si è arrivati; se non c'è, naviga verso la rotta di ripiego di
     * {@link Route#fromToken(String)}.
     * @return {@code false} se l'utente ha rifiutato di abbandonare un modulo con modifiche non salvate
     * @see #navigateBack(Consumer)
     */
    public static boolean navigateBack() {
        return Router.navigateBack(Route.fromToken(null), null);
    }

    /**
     * Torna alla pagina da cui si è arrivati; se non c'è, naviga verso la rotta di ripiego di
     * {@link Route#fromToken(String)}.
     * @param afterShow azione da eseguire sulla cornice quando la pagina è stata mostrata, ad esempio
     *                  {@code AppShell::openProfile}; una sola volta
     * @return {@code false} se l'utente ha rifiutato di abbandonare un modulo con modifiche non salvate
     * @implNote L'azione vale solo per questa navigazione: se l'utente annulla la conferma di abbandono o la pagina non
     * si mostra, viene scartata; ricaricando o con "indietro" non si ripete.
     */
    public static boolean navigateBack(Consumer<AppShell> afterShow) {
        return Router.navigateBack(Route.fromToken(null), afterShow);
    }

    /**
     * Esce dall'account e porta alla pagina di login.
     * <p>
     * Prima chiede conferma delle eventuali modifiche non salvate del modulo aperto: se l'utente annulla, resta nel
     * modulo con i valori e la sessione aperta. Se il logout fallisce, resta nella stessa pagina con un avviso.
     * </p>
     */
    public static void logout() {
        Session.logout();
    }

    /**
     * Verifica se una chiamata RPC è fallita perché l'utente non è più autenticato.
     * @return {@code true} se l'utente è stato reindirizzato alla pagina di login, {@code false} altrimenti
     */
    public static boolean redirectIfSessionExpired(Throwable caught) {
        return Session.redirectIfSessionExpired(caught);
    }

    @Override
    public void onModuleLoad() {
        StyleInjector.inject(AppResources.INSTANCE.css().getText(), true);
        // Conferma in caso di chiusura o ricaricamento.
        FormGuard.installClosingHandler();
        // Gestione dei pulsanti Indietro e Avanti e caricamento iniziale.
        Router.start();
    }
}
