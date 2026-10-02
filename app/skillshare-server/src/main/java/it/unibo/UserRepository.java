package it.unibo;

public interface UserRepository {
    boolean salva(Utente utente);

    Utente trovaPerEmail(String email);
}
