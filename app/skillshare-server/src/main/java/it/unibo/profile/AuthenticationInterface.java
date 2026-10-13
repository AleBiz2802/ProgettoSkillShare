package it.unibo.profile;

public interface AuthenticationInterface {

    StoredUser trovaPerEmail(String email);
    String normalizzaEmail(String email);
}