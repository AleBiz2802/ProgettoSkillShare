package it.unibo.announcement;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;

import it.unibo.profile.Utente;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.util.Collections;
import java.util.List;

public class AnnouncementServiceImpl extends RemoteServiceServlet implements AnnouncementService{

    private static final String SESSION_USER_KEY = "user";

   

    @Override
    public List<Annuncio> getMieiAnnunci() {
        HttpSession session =getThreadLocalRequest().getSession(false);

        if (session == null) {
            return Collections.emptyList();
        }

        Utente user =(Utente) session.getAttribute(SESSION_USER_KEY);

        if (user == null) {
            return Collections.emptyList();
        }
        return repository.trovaAnnunciPerUtente(user.getEmail());
        
    }
    
}
