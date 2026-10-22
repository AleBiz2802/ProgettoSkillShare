package it.unibo.profile;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

public class PhotoStorageTest {

    // JUnit creates a temporary directory for each test 
    @TempDir
    Path tempDir;

    private PhotoStorage storage;

        // Minimal PNG signature for testing PhotoStorage
    private static final byte[] PNG = {
        (byte) 0x89, 'P', 'N', 'G',
        0x0D, 0x0A, 0x1A, 0x0A
    };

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
    
}
