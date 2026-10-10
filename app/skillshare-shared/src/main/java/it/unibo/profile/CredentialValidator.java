package it.unibo.profile;

/**Validatore per controlli delle credenziali utente lato sia frontend che backend*/
public class CredentialValidator {

    /**
     * Verifica la presenza e correttezza dell' email
     *
     * @param email email da controllare
     * @return true se l'email è valida, altrimenti false
     */
    public static boolean validaEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        return email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    }

    /**
     * Verifica che la password rispetti i requisiti minimi.
     *
     *
     * @param password password da controllare
     * @return true se la password è valida, altrimenti false
     */
    public static boolean validaPassword(String password) {
        if (password == null || password.trim().isEmpty() || password.length() < 8) {
            return false;
        }
        return password.matches(".*[^a-zA-Z0-9].*");
    }

    /**
     * Verifica che le due password durante la registrazione coincidano
     *
     * @param password password inserita dall'utente
     * @param confermaPassword password inserita dall'utente
     * @return true se le due password coincidono, altrimenti false
     */
    public static boolean coincide(String password, String confermaPassword) {
        if (password == null || confermaPassword == null) {
            return false;
        }
        return password.equals(confermaPassword);
    }

}
