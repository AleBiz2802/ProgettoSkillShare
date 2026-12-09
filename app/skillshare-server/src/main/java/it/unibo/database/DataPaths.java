package it.unibo.database;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Cartelle dei dati: database e foto profilo stanno nella cartella {@code app} del progetto. */
public final class DataPaths {
    private static final Path SERVER_MODULE = Path.of("skillshare-server");
    private static final Path WEBAPP_IMAGES = SERVER_MODULE.resolve(Path.of("src", "main", "webapp", "images"));

    private DataPaths() {
    }

    /**
     * Cartella {@code app} dei dati, quella che contiene il modulo {@code skillshare-server}.
     * @return {@code DATA_DIR} se impostata (in Docker è la cartella {@code app} montata), altrimenti
     * {@link #workingAppDir()}
     */
    public static Path appDir() {
        String dataDir = System.getenv("DATA_DIR");
        if (dataDir != null && !dataDir.isBlank()) {
            return Path.of(dataDir);
        }
        return workingAppDir();
    }

    /** @return la cartella di lavoro */
    public static Path workingAppDir() {
        for (Path candidate : List.of(Path.of(""), Path.of("app"))) {
            if (Files.isDirectory(candidate.resolve(SERVER_MODULE))) {
                return candidate;
            }
        }
        return Path.of("");
    }

    /**
     * Cartella delle immagini statiche del server nella cartella {@code app} dei dati.
     * @return {@link #imagesIn(Path) imagesIn}({@link #appDir()})
     */
    public static Path webappImages() {
        return imagesIn(appDir());
    }

    /**
     * Cartella delle immagini statiche del server
     * @param appDir cartella {@code app}
     * @return la cartella dentro {@code appDir}, o {@code null} se non esiste
     */
    public static Path imagesIn(Path appDir) {
        Path images = appDir.resolve(WEBAPP_IMAGES);
        return Files.isDirectory(images) ? images : null;
    }
}
