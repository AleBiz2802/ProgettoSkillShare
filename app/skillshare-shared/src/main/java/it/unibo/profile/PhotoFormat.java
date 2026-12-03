package it.unibo.profile;

import java.util.Locale;

/**
 * Formati accettati per l'immagine del profilo.
 * <p>
 * Estensione e tipo di contenuto derivano dal nome della costante
 * (es. {@code PNG -> png, image/png}), come il token di {@code Route}.
 * </p>
 */
public enum PhotoFormat {
    PNG, JPEG, GIF, WEBP;

    /** @return l'estensione dei file salvati: il nome della costante in minuscolo */
    public String extension() {
        return this == JPEG ? "jpg" : name().toLowerCase(Locale.ROOT);
    }

    /** @return il tipo di contenuto: {@code image/} seguito dal nome della costante in minuscolo */
    public String contentType() {
        return "image/" + name().toLowerCase(Locale.ROOT);
    }

    /**
     * Cerca il formato di una data estensione
     * @param extension l'estensione senza il punto (es. {@code png}) oppure un nome di file che termina con essa (es. {@code foto.png})
     * @return il formato corrispondente, oppure {@code null} se l'estensione non è supportata
	 * @implNote case insensitive
     */
    public static PhotoFormat fromExtension(String extension) {
        if (extension == null) return null;
        String name = extension.substring(extension.lastIndexOf('.') + 1);
        for (PhotoFormat format : values()) {
            if (format.extension().equalsIgnoreCase(name))
                return format;
        }
        return null;
    }

    /** @return i tipi di contenuto di tutti i formati separati da virgola, come richiede l'attributo {@code accept} */
    public static String acceptAttribute() {
        StringBuilder accept = new StringBuilder();
        for (PhotoFormat format : values()) {
            if (!accept.isEmpty()) accept.append(',');
            accept.append(format.contentType());
        }
        return accept.toString();
    }
}
