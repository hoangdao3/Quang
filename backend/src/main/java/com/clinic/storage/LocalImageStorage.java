package com.clinic.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Service
public class LocalImageStorage {
    private final Path directory;
    private static final Map<String, String> EXTENSIONS = Map.of(
        "image/png", ".png", "image/jpeg", ".jpg", "image/webp", ".webp", "image/gif", ".gif");

    public LocalImageStorage(@Value("${app.upload-directory}") String directory) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
    }

    public String store(MultipartFile file, boolean includeId) throws IOException {
        String extension = EXTENSIONS.get(file.getContentType());
        if (file.isEmpty() || extension == null) throw new IllegalArgumentException("Chỉ chấp nhận ảnh PNG, JPEG, WEBP hoặc GIF.");
        Files.createDirectories(directory);
        String id = UUID.randomUUID() + extension;
        try (var input = file.getInputStream()) { Files.copy(input, directory.resolve(id)); }
        String url = ServletUriComponentsBuilder.fromCurrentContextPath().path("/uploads/").path(id).toUriString();
        return includeId ? url + "|" + id : url;
    }

    public void delete(String id) throws IOException {
        if (id == null || !id.matches("[a-fA-F0-9-]+\\.(png|jpg|webp|gif)")) return;
        Path file = directory.resolve(id).normalize();
        if (file.getParent().equals(directory)) Files.deleteIfExists(file);
    }
}
