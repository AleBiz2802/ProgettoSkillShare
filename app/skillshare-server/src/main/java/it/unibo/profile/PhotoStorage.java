package it.unibo.profile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import java.util.regex.Pattern;


/** Classe per verificazione del tipo del foto
 * <p> Invece di guardare il nome o l'estensione che sono modificabili, guarda ai primi byte e crea un UUID che non e' modificabile</p>
 */
public class PhotoStorage {
    public static final int MAX_BYTES = 10 * 1024 * 1024;

    private static final Pattern VALID_NAME = Pattern.compile(
        "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(png|jpg|gif|webp)$");

    private final Path dir;

    public PhotoStorage(Path dir) { this.dir = dir; }

    /** $DATA_DIR/photos se DATA_DIR è impostata, altrimenti ./photos */
    public static Path defaultDir() {
        String dataDir = System.getenv("DATA_DIR");
        if (dataDir != null && !dataDir.trim().isEmpty()) {
            return Paths.get(dataDir, "photos");
        }
        return Paths.get("photos");
    }

    public String save(InputStream in) throws IOException {
        byte[] data = in.readNBytes(MAX_BYTES + 1);
        if (data.length == 0)          throw new IllegalArgumentException("File vuoto");
        if (data.length > MAX_BYTES)   throw new IllegalArgumentException(ProfileError.IMAGE_TOO_LARGE.name());
        String ext = detectExtension(data);
        if (ext == null)               throw new IllegalArgumentException(ProfileError.IMAGE_FORMAT.name());

        Files.createDirectories(dir);
        String name = UUID.randomUUID() + "." + ext;
        Files.write(dir.resolve(name), data);
        return name;
    }

    public Path resolve(String name) {
        if (!isValidName(name)) return null;
        Path p = dir.resolve(name);
        return Files.isRegularFile(p) ? p : null;
    }

    public void delete(String name) {
        if (!isValidName(name)) return;
        try { Files.deleteIfExists(dir.resolve(name)); } catch (IOException ignored) { }
    }

    public static boolean isValidName(String name) {
        return name != null && VALID_NAME.matcher(name).matches();
    }

    public static String contentTypeOf(String name) {
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".jpg")) return "image/jpeg";
        if (name.endsWith(".gif")) return "image/gif";
        return "image/webp";
    }

    static String detectExtension(byte[] d) {
        if (d.length >= 8 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G') return "png";
        if (d.length >= 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) return "jpg";
        if (d.length >= 6 && new String(d, 0, 4, StandardCharsets.ISO_8859_1).equals("GIF8")) return "gif";
        if (d.length >= 12
                && new String(d, 0, 4, StandardCharsets.ISO_8859_1).equals("RIFF")
                && new String(d, 8, 4, StandardCharsets.ISO_8859_1).equals("WEBP")) return "webp";
        return null;
    }
}
