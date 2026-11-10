package it.unibo.profile;

public class ProfileValidator {

    public static final int MAX_BIO_LENGTH = 500;

    public static ProfileError validateBio(String bio) {
        if (bio != null && bio.length() > MAX_BIO_LENGTH) {
            return ProfileError.BIO_TOO_LONG;
        }
        return null;
    }
}
