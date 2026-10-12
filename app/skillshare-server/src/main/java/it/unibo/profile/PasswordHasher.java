package it.unibo.profile;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.regex.Pattern;

/**Questa classe fornisce metodi statici per l'hashing e la verifica delle password.
 * La classe si occupa per il calcolo e la verifica dell'hash delle password (PBKDF2-HMAC-SHA256 con sale casuale).
 * @implNote Salt ed iterazioni non sono segreti e vengono memorizzati insieme all'hash della password.
 * La classe è {@code final} e non può essere estesa per evitare di introdurre vulnerabilità.
 * @see <a href=https://mojoauth.com/security-guides/pbkdf2-in-java#what-is-pbkdf2">OWASP Password Storage Cheat Sheet</a> - riferimento principale
 */
public final class PasswordHasher {
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 210_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom(); // SR è Thread-safe
    private static final String SEP = ":"; // separatore tipico

    /** Calcola l'hash della {@code password} con un salt casuale.
     * @return una <b>String</b> {@code iterazioni:salt:hash} codificata in {@code Base64}
     */
    public static String hash(char[] password) {
        byte[] salt = new byte[SALT_BYTES];
        SECURE_RANDOM.nextBytes(salt); // popola l'array salt con byte casuali (il salt effettivo)
        return ITERATIONS + SEP
                + Base64.getEncoder().encodeToString(salt) + SEP
                + Base64.getEncoder().encodeToString(derive(password, salt, ITERATIONS));
    }

    /**Verifica che l'hash della {@code password} fornita corrisponda all'hash fornito {@code stored}.
     * @param stored stringa {@code iterazioni:salt:storedHash} codificata in {@code Base64}
     * @implNote {@code MessageDigest.isEqual} confronta a tempo costante tutti i byte, anche se la lunghezza è diversa, evitando attacchi di timing.
     * Non sono presenti limiti superiori per le iterazioni.
     * @return - <b>true</b> se la {@code password} corrisponde;
     * <br> - <b>false</b> se la {@code password} o {@code stored} sono {@code null} o se il metodo fallisce.
     * */
    public static boolean verify(char[] password, String stored) {
        if (password == null || stored == null) return false;

        String[] parts = stored.split(Pattern.quote(SEP));
        if (parts.length != 3) return false;
        try {
            int iterations      = Integer.parseInt(parts[0]);
            byte[] salt         = Base64.getDecoder().decode(parts[1]);
            byte[] expectedHash = Base64.getDecoder().decode(parts[2]);
            byte[] actualHash = derive(password, salt, iterations);
            return MessageDigest.isEqual(expectedHash, actualHash);
        } catch (IllegalArgumentException e) {
            return false; // ⚠ Uno storedHash corrotto non viene rilanciato
        }
    }

    /** Deriva l'hash effettivo
     * @param password passata come {@code char[]}; a differenza di una {@code String} il suo contenuto può essere sovrascritto.
     * @param salt valore casuale associato alla password
     * @param iterations numero di iterazioni per l'algoritmo impostato
     * @return hash grezzo della password.
     *
     * */
    private static byte[] derive(char[] password, byte[] salt, int iterations) {
        PBEKeySpec keySpec = new PBEKeySpec(password, salt, iterations, HASH_BITS);
        // spec è il componente che viene derivato rappresentato
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(keySpec).getEncoded();
        } catch (GeneralSecurityException gse) {
            throw new IllegalStateException("Password hashing error", gse);
        } finally {
            keySpec.clearPassword();
            //  Riduce la finestra temporale in cui la password resta in RAM
        }
    }
}
