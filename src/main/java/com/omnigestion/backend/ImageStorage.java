package com.omnigestion.backend;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Validates uploaded images and stores them under a random name inside the uploads folder.
 */
@Component
public class ImageStorage {

    private static final String INVALID_FORMAT = "Formato de imagen no permitido. Use JPG, PNG o WEBP.";
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");
    private static final Map<String, String> EXTENSION_BY_CONTENT_TYPE = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp");

    private final Path root;

    public ImageStorage() {
        this(Paths.get("./uploads"));
    }

    ImageStorage(Path root) {
        this.root = root;
    }

    /**
     * Stores the image in root/folder and returns the generated file name (the value saved in the DB).
     */
    public String store(MultipartFile file, String folder) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("El archivo está vacío");
        }

        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!EXTENSION_BY_CONTENT_TYPE.containsKey(contentType)) {
            throw new IllegalArgumentException(INVALID_FORMAT);
        }

        String extension = extensionOf(file.getOriginalFilename());
        if (extension.isEmpty()) {
            extension = EXTENSION_BY_CONTENT_TYPE.get(contentType);
        }
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException(INVALID_FORMAT);
        }

        // The client's file name is never part of the stored path
        Path dir = root.resolve(folder).toAbsolutePath().normalize();
        Path target = dir.resolve(UUID.randomUUID() + "." + extension).normalize();
        if (!target.startsWith(dir)) {
            throw new IllegalArgumentException("Nombre de archivo inválido");
        }

        Files.createDirectories(dir);
        Files.copy(file.getInputStream(), target);
        return target.getFileName().toString();
    }

    private static String extensionOf(String originalFilename) {
        if (originalFilename == null) {
            return "";
        }
        String name = originalFilename.substring(
                Math.max(originalFilename.lastIndexOf('/'), originalFilename.lastIndexOf('\\')) + 1);
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
