package it.unibo.adv;


import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;
import it.unibo.profile.AuthException;

/**
 * Implementazione server del servizio di inserimento annunci.
 * <p>
 *     Riceve le chiamate RPC dal client e delega la logica applicativa
 *     alle classi dedicate, mantenendo la servlet semplice e funzionale.
 * </p>
 */

public class AdvServiceImpl extends RemoteServiceServlet implements AdvService {
    private final AdvAdderManager manager;

    /**Costruttore usato dal server.
     * <p>
     *     Crea il {@link AdvAdderManager} con il repository usato per salvare gli annunci
     * </p>
     */
    public AdvServiceImpl() {
       this.manager=new AdvAdderManager(new AdvAdderExecutor());

    }

    /**Costruttore usato nei test.
     * <p> Permette di iniettare un {@link AdvAdderManager} mockato. </p>
     */
    AdvServiceImpl(AdvAdderManager manager){
        this.manager=manager;
    }

    /**Gestisce la richiesta di pubblicazione di un annuncio ricevuta dal client.
     * @implNote delega direttamente a {@link AdvAdderManager#addOnDb(Advert, String)} la logica di pubblicazione.
     */
    @Override
    public Advert addNewAdv(Advert advert, String mailUtente) throws AuthException, AdvException {
        return manager.addOnDb(advert, mailUtente);
    }


}
