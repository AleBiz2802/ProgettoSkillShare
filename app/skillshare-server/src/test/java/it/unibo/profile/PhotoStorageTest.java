package it.unibo.profile;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import java.awt.image.BufferedImage;

public class PhotoStorageTest {

    private static final int MAX_BYTES = PhotoUpload.MAX_BYTES;

    // JUnit creates a temporary directory for each test 
    @TempDir
    Path tempDir;

    private PhotoStorage storage;

    // Creates a small valid PNG image
    private byte[] validImage() throws Exception {
        BufferedImage image = new BufferedImage(1, 1,BufferedImage.TYPE_INT_RGB);

        ByteArrayOutputStream out =new ByteArrayOutputStream();

        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }


        // Minimal PNG signature for testing PhotoStorage
    private static final byte[] PNG = {
        (byte) 0x89, 'P', 'N', 'G',
        0x0D, 0x0A, 0x1A, 0x0A
    };

    // Checks whether the directory contains any files
    private boolean hasFiles() throws Exception {
        try (var files = Files.list(tempDir)) {
            return files.findAny().isPresent();
        }
    }

    @BeforeEach
    void setUp() {
        storage = new PhotoStorage(tempDir);
    }


    @Test
    void save_createsFileWithUuidName() throws Exception {
        PhotoStorage storage = new PhotoStorage(tempDir);

        String name = storage.save(
            new ByteArrayInputStream(PNG)
        );

        assertTrue(PhotoStorage.isValidName(name));
        assertTrue(name.endsWith(".png"));

        assertArrayEquals(
            PNG,
            Files.readAllBytes(tempDir.resolve(name))
        );
    }

    @Test
    void save_validImage() throws Exception {
        PhotoStorage storage = new PhotoStorage(tempDir);

        String name = storage.save(
                new ByteArrayInputStream(validImage())
        );

        assertNotNull(name);
        assertTrue(name.endsWith(".png"));
        assertTrue(Files.exists(tempDir.resolve(name)));
    }

    @Test
    void save_emptyFile() throws Exception {
        PhotoStorage storage = new PhotoStorage(tempDir);

        IllegalArgumentException exception =
                assertThrows(
                    IllegalArgumentException.class,
                    () -> storage.save(
                        new ByteArrayInputStream(new byte[0])
                    )
                );

        assertEquals("File vuoto", exception.getMessage());
        assertFalse(hasFiles());
    }

    @Test
    void save_imageTooLarge() throws Exception {
        PhotoStorage storage = new PhotoStorage(tempDir);

        byte[] data = new byte[MAX_BYTES + 1];

        IllegalArgumentException exception =
                assertThrows(
                    IllegalArgumentException.class,
                    () -> storage.save(
                        new ByteArrayInputStream(data)
                    )
                );

        assertEquals(
                ProfileError.IMAGE_TOO_LARGE.name(),
                exception.getMessage()
        );

        assertFalse(hasFiles());
    }

    @Test
    void save_invalidFormat() throws Exception {
        PhotoStorage storage = new PhotoStorage(tempDir);

        byte[] data = "This is not an image".getBytes();

        IllegalArgumentException exception =
                assertThrows(
                    IllegalArgumentException.class,
                    () -> storage.save(
                        new ByteArrayInputStream(data)
                    )
                );

        assertEquals(
                ProfileError.IMAGE_FORMAT.name(),
                exception.getMessage()
        );

        assertFalse(hasFiles());
    }

    @Test
    void save_sizeCheckedBeforeFormat() throws Exception {
        PhotoStorage storage = new PhotoStorage(tempDir);

        byte[] data = new byte[MAX_BYTES + 1];

        IllegalArgumentException exception =
                assertThrows(
                    IllegalArgumentException.class,
                    () -> storage.save(
                        new ByteArrayInputStream(data)
                    )
                );

        assertEquals(
                ProfileError.IMAGE_TOO_LARGE.name(),
                exception.getMessage()
        );

        assertFalse(hasFiles());
    }


@Test
void save_invalidUploadPreservesExistingPhoto() throws Exception {

    // Save a valid photo
    byte[] originalPhoto = validImage();

    String originalName = storage.save(
            new ByteArrayInputStream(originalPhoto)
    );

    // Attempt to upload an invalid photo
    byte[] invalidPhoto = "Invalid image".getBytes();

    IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> storage.save(
                    new ByteArrayInputStream(invalidPhoto)
            )
    );

    // Verify the error
    assertEquals(
            ProfileError.IMAGE_FORMAT.name(),
            exception.getMessage()
    );

    // Verify that the existing photo is still there
    assertTrue(Files.exists(tempDir.resolve(originalName)));

    // Verify that its contents haven't changed
    assertArrayEquals(
            originalPhoto,
            Files.readAllBytes(tempDir.resolve(originalName))
    );

    // Verify that no additional files were created
    try (var files = Files.list(tempDir)) {
        assertEquals(1, files.count());
    }
}

    
}
