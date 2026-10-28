package it.unibo.announcement;

import java.util.List;

import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;

@RemoteServiceRelativePath("announcements")
public interface AnnouncementService extends RemoteService{
    /** Fa vedere gli annunci dell'utente.
     * @param user Utente della sessione
     * @return la lista degli annunci
     */
    List<Annuncio> getMieiAnnunci();
}
