package edu.iiitb.esd.employee.storage;

import edu.iiitb.esd.employee.common.ApiException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Stores employee photos as files on disk (NOT as a BLOB). The database keeps only the
 * generated file name, e.g. "3f2c...e1.jpg".
 */
@Service
public class PhotoStorageService {

    private static final Logger log = LoggerFactory.getLogger(PhotoStorageService.class);

    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp");

    /** Only names we generated ourselves are ever read or deleted, which rules out path traversal. */
    private static final Pattern SAFE_NAME = Pattern.compile(
            "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(jpg|png|webp)$");

    private final Path root;

    public PhotoStorageService(@Value("${app.upload-dir}") String uploadDir) throws IOException {
        this.root = Path.of(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(root);
        log.info("Employee photos are stored in {}", root);
    }

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("photo", "Add a photograph of the employee.");
        }
        String ext = EXTENSIONS.get(file.getContentType());
        if (ext == null) {
            throw ApiException.badRequest("photo", "Photograph must be a JPEG, PNG or WebP image.");
        }
        try {
            byte[] bytes = file.getBytes();
            if (!hasImageSignature(ext, bytes)) {
                throw ApiException.badRequest("photo", "That file isn't a valid " + ext.toUpperCase() + " image.");
            }
            String name = UUID.randomUUID() + "." + ext;
            Files.write(root.resolve(name), bytes, StandardOpenOption.CREATE_NEW);
            return name;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save photo", e);
        }
    }

    public Resource load(String name) {
        if (name == null || !SAFE_NAME.matcher(name).matches()) {
            throw ApiException.notFound("Photo not found.");
        }
        Path path = root.resolve(name);
        if (!Files.isRegularFile(path)) {
            throw ApiException.notFound("Photo not found.");
        }
        return new FileSystemResource(path);
    }

    public MediaType mediaTypeOf(String name) {
        if (name.endsWith(".png")) return MediaType.IMAGE_PNG;
        if (name.endsWith(".webp")) return MediaType.parseMediaType("image/webp");
        return MediaType.IMAGE_JPEG;
    }

    public void deleteQuietly(String name) {
        if (name == null || !SAFE_NAME.matcher(name).matches()) return;
        try {
            Files.deleteIfExists(root.resolve(name));
        } catch (IOException e) {
            log.warn("Could not delete photo {}", name, e);
        }
    }

    /** Checks the file's magic bytes so a renamed .exe can't pose as a photo. */
    private static boolean hasImageSignature(String ext, byte[] b) {
        return switch (ext) {
            case "jpg" -> b.length > 3
                    && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
            case "png" -> b.length > 8
                    && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G';
            case "webp" -> b.length > 12
                    && new String(b, 0, 4, StandardCharsets.US_ASCII).equals("RIFF")
                    && new String(b, 8, 4, StandardCharsets.US_ASCII).equals("WEBP");
            default -> false;
        };
    }
}
