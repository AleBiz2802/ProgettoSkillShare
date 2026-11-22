package it.unibo.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class PhotoUploadTest {

    @Test
    void errorOf_profileErrorName_returnsError() {
        assertEquals(ProfileError.IMAGE_FORMAT, PhotoUpload.errorOf("IMAGE_FORMAT"));
        assertEquals(ProfileError.IMAGE_TOO_LARGE, PhotoUpload.errorOf("IMAGE_TOO_LARGE"));
    }
    @Test
    void errorOf_successResponse_returnsNull() {
        assertNull(PhotoUpload.errorOf(PhotoUpload.SUCCESS));
    }
    @Test
    void errorOf_unknownText_returnsNull() {
        assertNull(PhotoUpload.errorOf("file non valido"));
    }
    @Test
    void errorOf_nullResponse_returnsNull() {
        assertNull(PhotoUpload.errorOf(null));
    }
    @Test
    void errorOf_emptyResponse_returnsNull() {
        assertNull(PhotoUpload.errorOf(""));
    }
}
