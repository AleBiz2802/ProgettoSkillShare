package it.unibo;

import java.util.Arrays;
import java.util.Locale;

public class RegistrationService {
    private final UserRepository userRepository;

    public RegistrationService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Utente registra(String email, String password) throws AuthException {
        if (!CredentialValidator.isValidEmail(email)) {
            throw new AuthException("Email non valida");
        }
        if (!CredentialValidator.isValidPassword(password)) {
            throw new AuthException("Password non conforme");
        }

        char[] passwordChars = password.toCharArray();
        try {
            PasswordHasher.hash(passwordChars);
        } finally {
            Arrays.fill(passwordChars, '\0');
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        Utente utente = new Utente(normalizedEmail);
        if (!userRepository.salva(utente)) {
            throw new AuthException("Email già usata");
        }
        return utente;
    }
}
