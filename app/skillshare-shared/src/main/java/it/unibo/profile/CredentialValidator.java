package it.unibo.profile;

/**Regole di formato delle credenziali, condivise da client e server.
 */
public class CredentialValidator {
    /** Lunghezza minima di una password conforme */
    public static final int PWD_MIN_LENGTH = 8;

    /**Verifica che l'email abbia il formato <br> {@code parte_locale@dominio.estensione}.
     * <p> L'email è valida se: </p>
     * <ul>
     *   <li>contiene esattamente una {@code @};</li>
     *   <li>la parte locale non è vuota;</li>
     *   <li>dopo la {@code @} contiene almeno un punto, con caratteri prima e dopo;</li>
     *   <li>non contiene spazi.</li>
     * </ul>
     * @param email email da controllare
     * @return <b>true</b> se l'email rispetta il formato,
     * <br> <b>false</b> altrimenti o se è {@code null}
     */
    public static boolean isValidEmail(String email) {
        if (email == null || email.trim().isEmpty()) return false;
        return email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    }

    /**Verifica che la password sia conforme.
     * <p>
     * La password è conforme se:
     * </p>
     * <ul>
     *   <li>è lunga almeno {@value #PWD_MIN_LENGTH} caratteri;</li>
     *   <li>non è composta solo da spazi;</li>
     *   <li>contiene almeno un carattere che non sia alfanumerico: valgono come speciali anche <b>spazi</b> e <b>lettere accentate</b>.</li>
     * </ul>
     * @param password password da controllare
     * @return <b>true</b> se la password è conforme,
     * <br> <b>false</b> altrimenti o se è {@code null}
     */
    public static boolean isCompliantPassword(String password) {
        if (password == null || password.trim().isEmpty() || password.length() < PWD_MIN_LENGTH)
            return false;
        return password.matches(".*[^a-zA-Z0-9].*");
    }

    /**Verifica che la password e la sua conferma siano identiche.
     * <p>
     * Il confronto distingue maiuscole e minuscole e non ignora gli spazi.
     * </p>
     * @param password password inserita dall'utente
     * @param confirmationPwd conferma della password inserita dall'utente
     * @return <b>true</b> se le due stringhe coincidono,
     * <br> <b>false</b> altrimenti o se almeno una è {@code null}
     */
    public static boolean passwordsMatch(String password, String confirmationPwd) {
        if (password == null || confirmationPwd == null) return false;
        return password.equals(confirmationPwd);
    }

    /**Verifica che lo username rispetti i requisiti di formato.
     * <p>
     * Lo username è valido se:
     * </p>
     * <ul>
     *   <li>ha una lunghezza compresa tra 5 e 30 caratteri;</li>
     *   <li>contiene solo lettere, numeri, punti, trattini bassi o trattini;</li>
     * </ul>
     * @param username username da controllare
     * @return <b>true</b> se lo username rispetta il formato,
     * <br> <b>false</b> altrimenti o se è {@code null}
     */
    public static boolean isValidUsername(String username){
        if(username.length()<5 || username.length()>30 || username == null){
            return false;
        }
        else{
            return username.matches("^[a-zA-Z0-9._-]+$");
        }

    }
}
