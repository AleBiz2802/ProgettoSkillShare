package it.unibo;

import java.util.regex.Pattern;

public final class CredentialValidator {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern SPECIAL_CHAR_PATTERN =
            Pattern.compile(".*[^A-Za-z0-9].*");
    private static final int MIN_PASSWORD_LENGTH = 8;

    private CredentialValidator() {
    }

    public static boolean isValidEmail(String email) {
        if (email == null) {
            return false;
        }
        String normalized = email.trim();
        return !normalized.isEmpty() && EMAIL_PATTERN.matcher(normalized).matches();
    }

    public static boolean isValidPassword(String password) {
        if (password == null) {
            return false;
        }
        return password.length() >= MIN_PASSWORD_LENGTH
                && SPECIAL_CHAR_PATTERN.matcher(password).matches();
    }
}
