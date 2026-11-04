package it.unibo.profile;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**Punto di accesso alla sessione dell'utente autenticato
 */
public final class UserSession {
    private static final String SESSION_USER_KEY = "user";

    private UserSession() {}

    /**Recupera l'email dell'utente autenticato.
     * @param request richiesta corrente
     * @return <b>email</b> salvata nella sessione, <br> <b>null</b> se la sessione o l'attributo mancano
     */
    public static String getEmail(HttpServletRequest request){
        HttpSession session = request.getSession(false);
        return session == null ?
                null : (String) session.getAttribute(SESSION_USER_KEY);
    }
    /**Salva l'email nella sessione dell'utente autenticato.
     * @param session sessione in cui salvare l'email
     * @param email email dell'utente
     * @throws IllegalStateException se la sessione è invalidata
     */
    static void setEmail(HttpSession session, String email) throws IllegalStateException{
        session.setAttribute(SESSION_USER_KEY, email);
    }
}
