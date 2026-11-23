package it.unibo.profile;

/**
 * Contratto per l'upload di una foto del profilo.
 * <p>
 * Il server risponde al caricamento con {@link #SUCCESS} oppure con il nome di un {@link ProfileError};
 * il client interpreta la risposta con {@link #errorOf(String)}.
 * </p>
 */
public final class PhotoUpload {
    /** Nome del campo del modulo che contiene il file. */
    public static final String FIELD_NAME = "photo";
    /** Dimensione massima accettata per l'immagine, in byte. */
    public static final int MAX_BYTES = 10 * 1024 * 1024;
    /** Risposta del server a un caricamento riuscito. */
    public static final String SUCCESS = "UPLOAD_SUCCESS";

    private PhotoUpload() {}

    /**
     * Interpreta la risposta del server a un caricamento.
     * @param response corpo della risposta; può essere {@code null}
     * @return l'errore indicato dalla risposta, <br> oppure {@code null} se la risposta non è il nome di un {@link ProfileError}
     */
    public static ProfileError errorOf(String response) {
        if (response == null) return null;
        String name = response.trim();
        for (ProfileError error : ProfileError.values())
            if (error.name().equals(name)) return error;
        return null;
    }
}
