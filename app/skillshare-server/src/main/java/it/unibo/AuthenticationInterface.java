package it.unibo;

public interface AuthenticationInterface {

    StoredUser trovaPerEmail(String email);
    String normalizzaEmail(String email);
}