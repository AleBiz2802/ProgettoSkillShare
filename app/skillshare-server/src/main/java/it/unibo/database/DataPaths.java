package it.unibo.database;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Cartelle dei dati locali, usate quando {@code DATA_DIR} non è impostata.
 * <p>
 *    Non dipendono dalla cartella da cui parte il programma: Jetty parte da {@code app} ed ExchangeSeed dalla radice
 *    del progetto, ma entrambi usano lo stesso database e le stesse foto profilo.
 * </p>
 */
public final class DataPaths{
	private static final Path SERVER_MODULE = Path.of("skillshare-server");
	private static final Path WEBAPP_IMAGES = SERVER_MODULE.resolve(Path.of("src", "main", "webapp", "images"));

	private DataPaths(){}

	/**
	 * Cartella {@code app} del progetto, quella che contiene il modulo {@code skillshare-server}.
	 * @return la cartella di lavoro se contiene il modulo, altrimenti la sua sottocartella {@code app} se lo contiene,
	 *         altrimenti la cartella di lavoro
	 * @implNote La cartella del modulo, da cui partono i test, non è riconosciuta: da lì database e foto restano
	 *           nella cartella di lavoro e i test non aprono il database del progetto.
	 */
	public static Path appDir(){
		for (Path candidate : List.of(Path.of(""), Path.of("app")))
			if (Files.isDirectory(candidate.resolve(SERVER_MODULE)))
				return candidate;
		return Path.of("");
	}

	/**
	 * Cartella delle immagini statiche del server, {@code skillshare-server/src/main/webapp/images}.
	 * @return la cartella dentro {@link #appDir()}, o {@code null} se non esiste
	 */
	public static Path  webappImages(){
		Path images = appDir().resolve(WEBAPP_IMAGES);
		return Files.isDirectory(images) ? images : null;
	}
}
