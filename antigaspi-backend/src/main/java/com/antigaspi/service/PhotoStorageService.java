package com.antigaspi.service;

import com.antigaspi.config.AppProperties;
import com.antigaspi.web.ApiException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PhotoStorageService {
    public static final Pattern NAME = Pattern.compile("^[a-f0-9-]{36}\\.(jpg|png|webp)$");
    private static final long MAX_BYTES = 8L * 1024 * 1024;

    private final Path dir;

    public PhotoStorageService(AppProperties props) throws IOException {
        this.dir = Path.of(props.storage().photosDir()).toAbsolutePath().normalize();
        Files.createDirectories(dir);
    }

    public String save(MultipartFile file) {
        if (file == null || file.isEmpty()) throw ApiException.badRequest("Choisissez une image.");
        if (file.getSize() > MAX_BYTES) throw new ApiException(org.springframework.http.HttpStatus.PAYLOAD_TOO_LARGE, "Cette image dépasse 8 Mo : choisissez-en une plus légère.");
        try (InputStream in = file.getInputStream()) {
            byte[] head = in.readNBytes(12);
            String ext = extension(head);
            if (ext == null) throw ApiException.badRequest("Choisissez une image JPG, PNG ou WebP.");
            String name = UUID.randomUUID() + "." + ext;
            try (InputStream again = file.getInputStream()) {
                Files.copy(again, dir.resolve(name));
            }
            return name;
        } catch (IOException e) {
            throw new IllegalStateException("Échec de l'enregistrement de la photo", e);
        }
    }

    public Resource load(String name) {
        if (!NAME.matcher(name).matches()) throw ApiException.notFound("Photo introuvable.");
        Path p = dir.resolve(name).normalize();
        if (!p.startsWith(dir) || !Files.isRegularFile(p)) throw ApiException.notFound("Photo introuvable.");
        return new PathResource(p);
    }

    public static MediaType mediaType(String name) {
        if (name.endsWith(".png")) return MediaType.IMAGE_PNG;
        if (name.endsWith(".webp")) return MediaType.parseMediaType("image/webp");
        return MediaType.IMAGE_JPEG;
    }

    private static String extension(byte[] h) {
        if (h.length >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) return "jpg";
        if (h.length >= 8 && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G') return "png";
        if (h.length >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F' && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P') return "webp";
        return null;
    }
}
