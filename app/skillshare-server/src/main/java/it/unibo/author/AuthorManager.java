package it.unibo.author;

import it.unibo.profile.User;
import it.unibo.profile.UserRepository;

public class AuthorManager {
    private final UserRepository users;

    public AuthorManager(UserRepository users) {
        this.users = users;
    }

    public AuthorProfile getAuthorInfo(String username) throws AuthorException{
        User rawProfile = users.findByUsername(username);
        if (rawProfile == null) {
            throw new AuthorException(AuthorError.AUTHOR_NOT_FOUND);
        }
        AuthorProfile author = new AuthorProfile(rawProfile.getUsername(),rawProfile.getBio(), false, rawProfile.getTag());
        author.setHasPhoto(rawProfile.getPhoto() != null && !rawProfile.getPhoto().isBlank());

        return author;

    }
    
}
