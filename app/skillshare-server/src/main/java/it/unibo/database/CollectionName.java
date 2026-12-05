package it.unibo.database;

/**
 * Collezioni del database.
 * <p> {@link DatabaseCore} le crea e le conferma all'avvio e le restituisce con {@link DatabaseCore#collection(CollectionName)}. </p>
 * @implNote Il nome è quello salvato su disco: cambiarlo fa perdere l'accesso ai dati esistenti. <br>
 * @implSpec Una collezione nuova si aggiunge qui.
 */
public enum CollectionName{
	ADVERTS("adverts"),
	TAGS("tags"),
	USERS("users"),
	EXCHANGE_REQUESTS("exchangeRequests"),
	REVIEWS("reviews"),
	CHAT_MESSAGES("chatMessages");

	private final String name;

	CollectionName(String name){
		this.name = name;
	}

	/**
	 * Restituisce il nome della collezione nel database.
	 * @return il nome salvato su disco
	 */
	public String getName(){
		return name;
	}
}
