package it.unibo.profile;


import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Implementazione server del servizio di inserimento annunci.
 * <p>
 *     Riceve le chiamate RPC dal client e delega la logica applicativa
 *     alle classi dedicate, mantenendo la servlet semplice e funzionale.
 * </p>
 */

public class advServiceImpl extends RemoteServiceServlet implements advService {
    private static final String SESSION_USER_KEY = "user";
    private final advAdderManager manager;

    /**Costruttore usato dal server.
     * <p>
     *     Crea il {@link advAdderManager} con il repository usato per salvare gli annunci
     *
     * </p>
     */
    public advServiceImpl() {
       this.manager=new advAdderManager(new advAdderExecutor());

    }

    /**Costruttore usato nei test.
     * <p> Permette di iniettare un AuthenticationManager e un RegistrationManager mockati. </p>
     */
    advServiceImpl(advAdderManager manager){
        this.manager=manager;
    }

    /**Gestisce la richiesta di registrazione ricevuta dal client.
     * @implNote delega direttamente a {@link RegistrationManager#registra(String, String)} la logica di registrazione.
     */
    @Override
    public Annuncio addNewAdv(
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