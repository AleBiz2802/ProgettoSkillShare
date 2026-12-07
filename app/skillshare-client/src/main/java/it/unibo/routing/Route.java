package it.unibo.routing;

import com.google.gwt.http.client.URL;
import it.unibo.adv.AdvertsGUI;
import it.unibo.adv.ModifyAdvGUI;
import it.unibo.adv.MyAdvsGUI;
import it.unibo.adv.NewAdvGUI;
import it.unibo.author.AuthorGUI;
import it.unibo.booking.BookingGUI;
import it.unibo.chat.ChatGUI;
import it.unibo.exchange.ExchangeRequestGUI;
import it.unibo.profile.LogInGUI;
import it.unibo.profile.RegistrationGui;
import it.unibo.profile.User;
import it.unibo.profile.edit.ModifyProfileGUI;
import it.unibo.review.ReviewGUI;
import it.unibo.exchange.ModifyExchangeRequestGUI;
import it.unibo.exchange.ReceivedRequestsGUI;

import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Pagine raggiungibili dell'applicazione.
 * <p>
 * Il token di una rotta è il suo nome in minuscolo, con i trattini al posto dei caratteri di sottolineatura (es.
 * {@code my-advs}).  </p>
 * <p>Le rotte con parametro lo aggiungono dopo una barra, codificato (es.
 * {@code modify-adv/<ID annuncio>}): la pagina lo riceve come secondo argomento del costruttore.</p>
 */
public enum Route {
    LOGIN(user -> new LogInGUI(), false),
    REGISTER(user -> new RegistrationGui(), false),
    MODIFY_PROFILE(ModifyProfileGUI::new),
    NEW_ADV(NewAdvGUI::new),
    MODIFY_ADV(ModifyAdvGUI::new),
    MY_ADVS(MyAdvsGUI::new),
    ADVERTS(AdvertsGUI::new),
    EXCHANGE_REQUEST(ExchangeRequestGUI::new),
    MODIFY_EXCHANGE_REQUEST((user, requestId) -> new ModifyExchangeRequestGUI(requestId)),
    VIEW_AUTHOR(AuthorGUI::new),
    CHAT(ChatGUI::new),
    RECEIVED_REQUESTS((user, parameter) -> new ReceivedRequestsGUI(), false, true),
    BOOKINGS(user -> new BookingGUI()),
    REVIEW(ReviewGUI::new);

    public static final Route DEFAULT_ROUTE = ADVERTS;
    private static final String SEPARATOR = "/";
    @SuppressWarnings("GwtInconsistentSerializableClass")
    private final BiFunction<User,String,Page> factory;
    private final boolean takesParameter;
    private final boolean requiresLogin;

    /** Rotta senza parametro, riservata agli utenti autenticati. */
    Route(Function<User,Page> factory) {
        this(factory, true);
    }

    /** Rotta senza parametro. */
    Route(Function<User,Page> factory, boolean requiresLogin) {
        this((user, parameter) -> factory.apply(user), false, requiresLogin);
    }

    /** Rotta con parametro, riservata agli utenti autenticati. */
    Route(BiFunction<User,String,Page> factory) {
        this(factory, true, true);
    }

    /** Costruttore generale: indica se la rotta accetta un parametro e se richiede l'autenticazione. */
    Route(BiFunction<User,String,Page> factory, boolean takesParameter, boolean requiresLogin) {
        this.factory = factory;
        this.takesParameter = takesParameter;
        this.requiresLogin = requiresLogin;
    }

    /** Converte il token dell'URL nella rotta corrispondente: {@link #DEFAULT_ROUTE} se non ne esiste una. */
    public static Route fromToken(String token) {
        if (token == null || token.isEmpty()) {
            return DEFAULT_ROUTE;
        }
        int separator = token.indexOf(SEPARATOR);
        String name = (separator < 0 ? token : token.substring(0, separator)).toUpperCase().replace('-', '_');
        for (Route route : values()) {
            if (route.name().equals(name) && (separator < 0 || route.takesParameter)) {
                return route;
            }
        }
        return DEFAULT_ROUTE;
    }

    /** Decodifica il parametro del token: {@code null} se la codifica è malformata. */
    private static native String decodeParameter(String encoded) /*-{
		try {
			return $wnd.decodeURIComponent(
				encoded.replace(/\+/g, "%20")
			);
		} catch (error) {
			if (error instanceof $wnd.URIError) {
				return null;
			}
			throw error;
		}

	}-*/;

    public boolean requiresLogin() {
        return requiresLogin;
    }

    /**
     * Crea la pagina della rotta.
     * @param user  utente autenticato, {@code null} se la rotta non richiede il login
     * @param token token completo dell'URL, da cui si ricava l'eventuale parametro
     * @return la pagina; se la rotta ha un parametro assente o non valido, la pagina lo riceve {@code null}
     */
    public Page create(User user, String token) {
        return factory.apply(user, parameterOf(token));
    }

    /**
     * Restituisce il token della pagina.
     */
    public String token() {
        return name().toLowerCase().replace('_', '-');
    }

    /**
     * Costruisce il token di una rotta con parametro.
     * @param parameter parametro della rotta (es. l'ID di un annuncio): non vuoto
     * @return il token completo, con il parametro codificato
     * @throws IllegalStateException    se la rotta non ha parametro
     * @throws IllegalArgumentException se il parametro è {@code null} o vuoto
     * @implSpec Il parametro viene codificato con {@link URL#encodeQueryString(String)}.
     */
    public String token(String parameter) {
        if (!takesParameter) {
            throw new IllegalStateException("Questa rotta non accetta parametri");
        }
        if (parameter == null || parameter.trim().isEmpty()) {
            throw new IllegalArgumentException("Parametro mancante");
        }
        return token() + SEPARATOR + URL.encodeQueryString(parameter);
    }

    /**
     * Estrae dal token il parametro della rotta.
     * @return il parametro decodificato; <br> {@code null} se la rotta non ne ha, se manca, se è vuoto, se è codificato
     * male o se dopo di esso il token ha altri segmenti
     */
    private String parameterOf(String token) {
        if (!takesParameter || token == null) {
            return null;
        }
        int separator = token.indexOf(SEPARATOR);
        if (separator < 0) {
            return null;
        }
        String encoded = token.substring(separator + 1);
        if (encoded.contains(SEPARATOR)) {
            return null;
        }
        String parameter = decodeParameter(encoded);
        return parameter == null || parameter.trim().isEmpty() ? null : parameter;
    }
}
