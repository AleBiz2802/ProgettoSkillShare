package it.unibo.profile;

/**
 * Implementazione di {@link AuthenticationInterface} basata su MapDB.
 * <p>
 * Estende {@link MapDBUserRepository}, da cui eredita l'accesso alla mappa
 * persistente degli utenti e i metodi di normalizzazione dell'email, e aggiunge
 * la verifica dell'esistenza di un utente tramite la sua email.
 * </p>
 *
 * @see AuthenticationInterface
 * @see MapDBUserRepository
 */
public class MapDBUserAuthRepository extends MapDBUserRepository implements AuthenticationInterface {

    /**
     * Verifica se esiste già un utente registrato con l'email specificata.
     * <p>
     * L'email viene prima normalizzata (ad esempio rimuovendo spazi e
     * uniformando le maiuscole/minuscole) e poi usata come chiave per la
     * ricerca nella mappa degli utenti.
     * </p>
     *
     * @param email l'email dell'utente da cercare
     * @return {@code true} se nel database è presente un utente con l'email
     *         (normalizzata) indicata, {@code false} altrimenti
     */
    @Override
    public boolean checkIfExists(String email) {
        String emailNorm = normalizzaEmail(email);
        return getDb().containsKey(emailNorm);
    }
}