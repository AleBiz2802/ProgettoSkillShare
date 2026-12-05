package it.unibo.booking;
import java.util.List;

import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;

import it.unibo.profile.AuthException;

@RemoteServiceRelativePath("booking")

public interface BookingService extends RemoteService {

    /** Ritorna tutte le prenotazioni dell'utente sia da insegnante che studente 
     * @return lista delle prenotazioni
     * @throws AuthException quando l'utente non ha accesso al sistema.
    */
    public List<Booking> getAllBookings()throws AuthException;

    
    /** Ritorna tutti i contatti che hanno il chat con l'utente
     * @return tutte le username delle persone che hanno una chat con'utente 
     * @throws AuthException se uetnet non ha accesso al sistema
     */
    List<String> getChatContacts() throws AuthException;

    
}
