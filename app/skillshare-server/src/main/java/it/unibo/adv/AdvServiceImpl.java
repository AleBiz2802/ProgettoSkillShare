package it.unibo.adv;


import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;
import it.unibo.profile.AuthException;
import it.unibo.profile.RegistrationManager;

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
     * <p> Permette di iniettare un AuthenticationManager e un RegistrationManager mockati. </p>
     */
    AdvServiceImpl(AdvAdderManager manager){
        this.manager=manager;
    }

    /**Gestisce la richiesta di registrazione ricevuta dal client.
     * @implNote delega direttamente a {@link RegistrationManager#registra(String, String, String)} (String, String)} la logica di registrazione.
     */
    @Override
    public Advert addNewAdv(
            String titolo,
            String descrizione,
            String dispOraria,
            String competenza,
            String mailUtente,
            float costoPrestazione
    ) throws AuthException {
        return manager.addOnDb(
                titolo,
                descrizione,
                dispOraria,
                competenza,
                mailUtente,
                costoPrestazione
        );
    }


}