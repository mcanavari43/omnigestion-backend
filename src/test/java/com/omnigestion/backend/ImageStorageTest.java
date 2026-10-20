package com.omnigestion.backend;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageStorageTest {

    private static final String UUID_REGEX = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";

    @TempDir
    Path root;

    private ImageStorage storage() {
        return new ImageStorage(root);
    }

    private static MockMultipartFile file(String name, String contentType) {
        return new MockMultipartFile("file", name, contentType, new byte[]{1, 2, 3});
    }

    @Test
    void storesJpgWithUuidName() throws IOException {
        // Act
        String jpg = storage().store(file("photo.JPG", "image/jpeg"), "products");

        // Assert
        assertTrue(jpg.matches(UUID_REGEX + "\\.jpg"));
    }

    @Test
    void storesPngWithUuidName() throws IOException {
        // Act
        String png = storage().store(file("logo.png", "image/png"), "products");

        // Assert
        assertTrue(png.matches(UUID_REGEX + "\\.png"));
        assertTrue(Files.exists(root.resolve("products").resolve(png)));
    }

    @Test
    void storesWebpWithUuidName() throws IOException {
        // Act
        String webp = storage().store(file("pic.webp", "image/webp"), "products");

        // Assert
        assertTrue(webp.matches(UUID_REGEX + "\\.webp"));
    }

    @Test
    void pathTraversalNameIsStoredInsideFolder() throws IOException {
        // Act
        String name = storage().store(file("../../evil.jpg", "image/jpeg"), "products");

        // Assert
        assertTrue(name.matches(UUID_REGEX + "\\.jpg"));
        assertTrue(Files.exists(root.resolve("products").resolve(name)));
        try (var files = Files.list(root)) {
            assertEquals(1, files.count());
        }
    }

    @Test
    void rejectsTextFile() {
        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> storage().store(file("notes.txt", "text/plain"), "products"));

        // Assert
        assertEquals("Formato de imagen no permitido. Use JPG, PNG o WEBP.", ex.getMessage());
    }

    @Test
    void rejectsDisallowedExtensionEvenWithImageContentType() {
        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> storage().store(file("script.html", "image/png"), "products"));
    }

    @Test
    void rejectsEmptyFile() {
        // Arrange
        MockMultipartFile empty = new MockMultipartFile("file", "photo.jpg", "image/jpeg", new byte[0]);

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> storage().store(empty, "products"));
    }

    @Test
    void derivesExtensionFromContentTypeWhenMissing() throws IOException {
        // Act
        String name = storage().store(file("receipt", "image/png"), "expenses");

        // Assert
        assertTrue(name.matches(UUID_REGEX + "\\.png"));
        assertTrue(Files.exists(root.resolve("expenses").resolve(name)));
    }
}
