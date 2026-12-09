package it.unibo.profile;

import it.unibo.database.DataPaths;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Classe per verificazione del tipo del foto
 * <p>
 * Invece di guardare il nome o l'estensione che sono modificabili,
 * guarda ai primi byte e crea un UUID che non e' modificabile
 * </p>
 */
public class PhotoStorage{
	private static final Pattern VALID_NAME = Pattern.compile(
			"^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(" + extensionsRegex() + ")$"
	);
	private final Path dir;

	public PhotoStorage(Path dir){
		this.dir = dir;
	}

	/**
	 * Cartella delle foto profilo.
	 * @return {@code $DATA_DIR/photos} se DATA_DIR è impostata, altrimenti le immagini statiche del server
	 *         ({@link DataPaths#webappImages()}); {@code ./photos} se non si trovano
	 */
	public static Path defaultDir(){
		String dataDir = System.getenv("DATA_DIR");
		if (dataDir != null && !dataDir.trim().isEmpty()){
			return Paths.get(dataDir, "photos");
		}
		Path images = DataPaths.webappImages();
		return images != null ? images : Paths.get("photos");
	}

	public static boolean isValidName(String name){
		return name != null && VALID_NAME.matcher(name).matches();
	}

	public static String contentTypeOf(String name){
		PhotoFormat format = PhotoFormat.fromExtension(name);
		return format == null ? PhotoFormat.WEBP.contentType() : format.contentType();
	}
	/** Deriva il formato dell'immagine dai suoi byte
	 * @return il formato supportato dell'immagine, o <br> {@code null} se non è supportato
	 */
	static PhotoFormat detectFormat(byte[] d){
		if (d.length >= 8 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G')
			return PhotoFormat.PNG;
		if (d.length >= 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF)
			return PhotoFormat.JPEG;
		if (d.length >= 6 && new String(d, 0, 4, StandardCharsets.ISO_8859_1).equals("GIF8"))
			return PhotoFormat.GIF;
		if (d.length >= 12 &&
				new String(d, 0, 4, StandardCharsets.ISO_8859_1).equals("RIFF") &&
				new String(d, 8, 4, StandardCharsets.ISO_8859_1).equals("WEBP"))
			return PhotoFormat.WEBP;
		return null;
	}

	/** Formatta le estensioni dei formati supportati per l'uso in una regex
	 * @return le estensioni dei formati supportati separate da {@code |} */
	private static String extensionsRegex(){
		StringBuilder extensions = new StringBuilder();
		for (PhotoFormat format : PhotoFormat.values()){
			if (!extensions.isEmpty()) extensions.append('|');
			extensions.append(format.extension());
		}
		return extensions.toString();
	}

	public String save(InputStream in) throws IOException{
		byte[] data = in.readNBytes(PhotoUpload.MAX_BYTES + 1);
		if (data.length == 0) throw new IllegalArgumentException("File vuoto");
		if (data.length > PhotoUpload.MAX_BYTES)
			throw new IllegalArgumentException(ProfileError.IMAGE_TOO_LARGE.name());
		PhotoFormat format = detectFormat(data);
		if (format == null) throw new IllegalArgumentException(ProfileError.IMAGE_FORMAT.name());

		Files.createDirectories(dir);
		String name = UUID.randomUUID() + "." + format.extension();
		Files.write(dir.resolve(name), data);
		return name;
	}

	public Path resolve(String name){
		if (!isValidName(name)) return null;
		Path photoPath = dir.resolve(name);
		return Files.isRegularFile(photoPath) ? photoPath : null;
	}

	public void delete(String name){
		if (!isValidName(name)) return;
		try{
			Files.deleteIfExists(dir.resolve(name));
		} catch (IOException ignored){}
	}
}
