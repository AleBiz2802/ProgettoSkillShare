package it.unibo.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class PhotoFormatTest {

    @Test
    void extension_jpeg_returnsJpg() {
        assertEquals("jpg", PhotoFormat.JPEG.extension());
    }
    @Test
    void extension_otherFormats_returnLowercaseName() {
        assertEquals("png", PhotoFormat.PNG.extension());
        assertEquals("gif", PhotoFormat.GIF.extension());
        assertEquals("webp", PhotoFormat.WEBP.extension());
    }
    @Test
    void contentType_everyFormat_isImagePrefixPlusLowercaseName() {
        assertEquals("image/png", PhotoFormat.PNG.contentType());
        assertEquals("image/jpeg", PhotoFormat.JPEG.contentType());
        assertEquals("image/gif", PhotoFormat.GIF.contentType());
        assertEquals("image/webp", PhotoFormat.WEBP.contentType());
    }
    @Test
    void fromExtension_supportedExtension_returnsFormat() {
        assertEquals(PhotoFormat.JPEG, PhotoFormat.fromExtension("jpg"));
        assertEquals(PhotoFormat.WEBP, PhotoFormat.fromExtension("webp"));
    }
    @Test
    void fromExtension_fileName_returnsFormatOfLastExtension() {
        assertEquals(PhotoFormat.PNG, PhotoFormat.fromExtension("foto.png"));
        assertEquals(PhotoFormat.JPEG, PhotoFormat.fromExtension("ab.jpg"));
    }
    @Test
    void fromExtension_differentCase_returnsFormat() {
        assertEquals(PhotoFormat.PNG, PhotoFormat.fromExtension("PNG"));
        assertEquals(PhotoFormat.JPEG, PhotoFormat.fromExtension("Foto.JpG"));
    }
    @Test
    void fromExtension_unsupportedExtension_returnsNull() {
        assertNull(PhotoFormat.fromExtension("bmp"));
        assertNull(PhotoFormat.fromExtension("foto.bmp"));
        assertNull(PhotoFormat.fromExtension("foto."));
        assertNull(PhotoFormat.fromExtension(""));
        assertNull(PhotoFormat.fromExtension(null));
    }
    @Test
    void acceptAttribute_allFormats_listsEveryMimeTypeSeparatedByComma() {
        assertEquals("image/png,image/jpeg,image/gif,image/webp", PhotoFormat.acceptAttribute());
    }
}
